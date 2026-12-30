package jsettlers.main;

import java.io.File;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import jsettlers.common.menu.IMultiplayerConnector.MapDownloadResult;
import jsettlers.logic.map.loading.MapLoader;
import jsettlers.logic.map.loading.list.DirectoryMapLister.ListedMapFile;
import jsettlers.logic.map.loading.list.MapList;
import jsettlers.main.datatypes.JoinableGame;
import jsettlers.network.client.NetworkClient;
import jsettlers.network.common.packets.ArrayOfMatchInfosPacket;
import jsettlers.network.common.packets.MapInfoPacket;
import jsettlers.network.common.packets.MapTransferPacket;
import jsettlers.network.infrastructure.channel.AsyncChannel;
import jsettlers.network.infrastructure.channel.Channel;
import jsettlers.network.infrastructure.channel.socket.ISocketFactory;
import jsettlers.network.server.ServerManager;
import jsettlers.network.server.db.inMemory.InMemoryDB;

import static org.junit.Assert.*;

public class MapTransferIT {
	@Rule public TemporaryFolder temp = new TemporaryFolder();
	private final ServerManager server = new ServerManager(new InMemoryDB());
	private final List<NetworkClient> clients = new ArrayList<>();
	private final List<Channel> channels = new ArrayList<>();
	private final LinkedBlockingQueue<ArrayOfMatchInfosPacket> listings = new LinkedBlockingQueue<>();

	private NetworkClient login(String id) throws Exception {
		try (ServerSocket listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			Socket socket = new Socket(listener.getInetAddress(), listener.getLocalPort());
			Socket accepted = listener.accept();
			socket.setTcpNoDelay(true);
			accepted.setTcpNoDelay(true);
			Channel channel = new Channel(ISocketFactory.DEFAULT_FACTORY.generateSocket(accepted));
			channels.add(channel);
			server.identifyNewChannel(channel);
			channel.start();
			NetworkClient client = new NetworkClient(new AsyncChannel(ISocketFactory.DEFAULT_FACTORY.generateSocket(socket)), null);
			clients.add(client);
			client.logIn(id, id, listings::offer);
			return client;
		}
	}

	@After
	public void close() {
		clients.forEach(NetworkClient::close);
		channels.forEach(Channel::close);
		server.shutdown();
	}

	@Test(timeout = 30000)
	public void transferThenJoin() throws Exception {
		checkMap("300-3-small_island.rmap");
	}

	@Test(timeout = 30000)
	public void preserveOriginalMapIdentity() throws Exception {
		checkMap("SpezialSumpf_20.map");
	}

	private void checkMap(String filename) throws Exception {
		File source = new File("maps/release", filename);
		if (!source.exists()) source = new File("../maps/release", filename);
		MapLoader selected = MapLoader.getLoaderForListedMap(new ListedMapFile(source));
		MapList.DefaultMapListFactory factory = new MapList.DefaultMapListFactory();
		factory.addResourcesDirectory(temp.getRoot());
		MapList maps = factory.getMapList();
		NetworkClient host = login("host");
		assertTrue(listings.poll(4, TimeUnit.SECONDS).supportsMapTransfers());
		MapTransferManager.offer(host.getMapTransfers(), selected);
		assertTrue(host.getMapTransfers().offers(selected.getMapId()));
		MapInfoPacket info = new MapInfoPacket(selected.getMapId(), selected.getMapName(), "", "", selected.getMaxPlayers());
		LinkedBlockingQueue<Boolean> joined = new LinkedBlockingQueue<>();
		host.openNewMatch("test", 2, info, 0, null, update -> joined.offer(true), null);
		assertNotNull(joined.poll(4, TimeUnit.SECONDS));
		NetworkClient guest = login("guest");
		ArrayOfMatchInfosPacket listing = listings.poll(4, TimeUnit.SECONDS);
		assertTrue(listing.supportsMapTransfers());
		JoinableGame game = new JoinableGame(listing.getMatches()[0], listing.supportsMapTransfers());
		assertNull(maps.getMapByIdNoDownload(game.getMapId()));
		assertEquals(0, guest.getMapTransfers().request("missing", MapTransferPacket.INFO).getSize());
		// An unrelated local file with this name must survive the transfer.
		File existing = new File(maps.getMapsDirectory(), selected.getMapName() + ".rmap");
		File other = new File(source.getParentFile(), "300-3-volcano_mountain.rmap");
		if (filename.endsWith(".rmap")) Files.copy(other.toPath(), existing.toPath());
		List<Integer> progress = new ArrayList<>();
		assertEquals(MapDownloadResult.SUCCESS, MapTransferManager.download(guest.getMapTransfers()::request, game, maps, progress::add));
		assertTrue(progress.size() > 2);
		assertEquals(Integer.valueOf(100), progress.get(progress.size() - 1));
		if (filename.endsWith(".rmap")) {
			assertArrayEquals(Files.readAllBytes(other.toPath()), Files.readAllBytes(existing.toPath()));
		}
		MapLoader installed = factory.getMapList().getMapByIdNoDownload(game.getMapId());
		assertNotNull(installed);
		assertArrayEquals(Files.readAllBytes(source.toPath()), Files.readAllBytes(installed.getListedMap().getFile().toPath()));
		assertEquals(MapDownloadResult.SUCCESS, MapTransferManager.download(null, game, maps, percent -> fail()));
		LinkedBlockingQueue<Boolean> guestJoined = new LinkedBlockingQueue<>();
		guest.joinMatch(game.getId(), null, update -> guestJoined.offer(true), null);
		assertNotNull(guestJoined.poll(4, TimeUnit.SECONDS));
		assertNotNull(joined.poll(4, TimeUnit.SECONDS));
		assertEquals(2, host.getMatchInfo().getPlayers().length);
	}
}
