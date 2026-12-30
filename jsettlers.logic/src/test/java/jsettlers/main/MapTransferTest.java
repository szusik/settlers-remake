package jsettlers.main;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.concurrent.TimeoutException;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import jsettlers.common.menu.IMultiplayerConnector.MapDownloadResult;
import jsettlers.logic.map.loading.list.MapList;
import jsettlers.main.datatypes.JoinableGame;
import jsettlers.network.client.MapTransferService;
import jsettlers.network.common.packets.ArrayOfMatchInfosPacket;
import jsettlers.network.common.packets.MapInfoPacket;
import jsettlers.network.common.packets.MapTransferPacket;
import jsettlers.network.common.packets.MatchInfoPacket;
import jsettlers.network.common.packets.OpenNewMatchPacket;
import jsettlers.network.infrastructure.channel.packet.Packet;

import static org.junit.Assert.*;

public class MapTransferTest {
	@Rule public TemporaryFolder temp = new TemporaryFolder();
	private final MapInfoPacket info = new MapInfoPacket("map-id", "Island", "", "", 2);
	private final MatchInfoPacket match = new MatchInfoPacket("match", "Game", 2, info, null, null);
	private final JoinableGame game = new JoinableGame(match, true);
	private MapList maps;

	@Before
	public void setup() {
		MapList.DefaultMapListFactory factory = new MapList.DefaultMapListFactory();
		factory.addResourcesDirectory(temp.getRoot());
		maps = factory.getMapList();
	}

	private DataInputStream wire(Packet packet) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		packet.serialize(new DataOutputStream(bytes));
		return new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));
	}

	@Test
	public void legacyServerDoesNotReceiveTransferRequests() throws IOException {
		ArrayOfMatchInfosPacket packet = new ArrayOfMatchInfosPacket(new MatchInfoPacket[0]);
		ArrayOfMatchInfosPacket received = new ArrayOfMatchInfosPacket();
		received.deserialize(wire(packet));
		assertFalse(received.supportsMapTransfers());
		assertEquals(MapDownloadResult.OUTDATED, MapTransferManager.download(null, new JoinableGame(match, false), maps, n -> fail()));
		packet.enableMapTransfers();
		received.deserialize(wire(packet));
		assertTrue(received.supportsMapTransfers());
	}

	@Test
	public void legacyHostDoesNotOfferFiles() throws IOException {
		OpenNewMatchPacket packet = new OpenNewMatchPacket("game", 2, info, 0);
		OpenNewMatchPacket received = new OpenNewMatchPacket();
		received.deserialize(wire(packet));
		assertFalse(received.isMapOffered());
		packet.offerMap();
		received.deserialize(wire(packet));
		assertTrue(received.isMapOffered());
	}

	@Test
	public void noSpaceStopsBeforeFirstChunk() {
		File full = new File(temp.getRoot(), "maps") {
			@Override public long getUsableSpace() { return 1; }
		};
		MapList target = new MapList(Collections.emptyList(), null) {
			@Override public File getMapsDirectory() { return full; }
		};
		assertEquals(MapDownloadResult.NO_SPACE, MapTransferManager.download((id, offset) -> {
			assertEquals(MapTransferPacket.INFO, offset);
			return new MapTransferPacket(id, 1, offset).reply(2, ".rmap", new byte[32]);
		}, game, target, n -> fail()));
		assertEquals(0, full.list().length);
	}

	@Test
	public void timeoutCleansUpPartialFile() {
		assertEquals(MapDownloadResult.TIMEOUT, MapTransferManager.download((id, offset) -> {
			if (offset >= 0) throw new TimeoutException();
			return new MapTransferPacket(id, 1, offset).reply(42, ".rmap", new byte[32]);
		}, game, maps, n -> fail()));
		assertEquals(0, maps.getMapsDirectory().list().length);
	}

	@Test
	public void corruptContentIsNotInstalledEvenWithMatchingDigest() {
		byte[] invalid = new byte[100];
		byte[] hash = MapTransferService.newDigest().digest(invalid);
		assertEquals(MapDownloadResult.INVALID, MapTransferManager.download((id, offset) ->
				new MapTransferPacket(id, 1, offset).reply(invalid.length, ".rmap", offset < 0 ? hash : invalid),
				game, maps, n -> assertTrue(n < 100)));
		assertEquals(0, maps.getMapsDirectory().list().length);
	}

	@Test
	public void noRemotePathsOrExecutableExtensions() {
		assertNull(MapTransferManager.localName("../elsewhere", ".map"));
		assertNull(MapTransferManager.localName("C:\\maps\\evil", ".map"));
		assertNull(MapTransferManager.localName("Island", ".exe"));
		assertFalse(MapTransferManager.localName("../elsewhere", ".rmap").contains("/"));
	}

	@Test(expected = IOException.class)
	public void malformedChunkIsRejected() throws IOException {
		MapTransferPacket malformed = new MapTransferPacket("m", 1, 0).reply(10, ".map", new byte[11]);
		new MapTransferPacket().deserialize(wire(malformed));
	}

	@Test
	public void cancelAfterFirstChunkRemovesPartialFile() {
		try {
			assertEquals(MapDownloadResult.FAILED, MapTransferManager.download((id, offset) -> {
				assertTrue(offset <= 0);
				byte[] data = new byte[offset == -1 ? 32 : MapTransferPacket.CHUNK_SIZE];
				return new MapTransferPacket(id, 1, offset).reply(MapTransferPacket.CHUNK_SIZE + 1, ".map", data);
			}, game, maps, n -> Thread.currentThread().interrupt()));
			assertTrue(Thread.currentThread().isInterrupted());
		} finally {
			Thread.interrupted();
		}
		assertEquals(0, maps.getMapsDirectory().list().length);
	}
}
