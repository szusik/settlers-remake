package jsettlers.network.client;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import jsettlers.network.common.packets.MapTransferPacket;

/** One connection, one hosted map and at most one outstanding download request. */
public final class MapTransferService {
	private static final AtomicLong NEXT_TOKEN = new AtomicLong(System.nanoTime());
	private final Consumer<MapTransferPacket> send;
	private final ArrayBlockingQueue<MapTransferPacket> replies = new ArrayBlockingQueue<>(1);
	private volatile MapTransferPacket awaiting;
	private volatile Offer offer;

	public MapTransferService(Consumer<MapTransferPacket> send) {
		this.send = send;
	}

	public static MessageDigest newDigest() {
		try {
			return MessageDigest.getInstance("SHA-256");
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Snapshot only the selected file. A peer can never select another file by name. */
	public void offer(String mapId, String extension, InputStream input) throws IOException {
		ByteArrayOutputStream buffer = new ByteArrayOutputStream();
		byte[] block = new byte[8192];
		int count;
		while ((count = input.read(block)) != -1) {
			if (buffer.size() + count > MapTransferPacket.MAX_SIZE) {
				throw new IOException("Map exceeds transfer limit");
			}
			buffer.write(block, 0, count);
		}
		if (buffer.size() == 0) throw new IOException("Empty map");
		offer = new Offer(mapId, extension, buffer.toByteArray());
	}

	public void clearOffer() {
		offer = null;
	}

	public boolean offers(String mapId) {
		Offer current = offer;
		return current != null && current.id.equals(mapId);
	}

	void receive(MapTransferPacket packet, String hostedMatch) {
		if (packet.isRequest()) {
			Offer current = offer;
			if (current != null && packet.getMatch().equals(hostedMatch)) {
				send.accept(current.answer(packet));
			}
			return;
		}
		MapTransferPacket request = awaiting;
		if (request != null && request.getToken() == packet.getToken() && request.getOffset() == packet.getOffset()
				&& request.getMatch().equals(packet.getMatch())) {
			replies.offer(packet);
		}
	}

	/** Called on a worker thread. Waiting here leaves the network receive loop free. */
	public synchronized MapTransferPacket request(String match, int offset) throws InterruptedException, TimeoutException {
		replies.clear();
		awaiting = new MapTransferPacket(match, NEXT_TOKEN.incrementAndGet(), offset);
		try {
			send.accept(awaiting);
			MapTransferPacket reply = replies.poll(15, TimeUnit.SECONDS);
			if (reply == null) throw new TimeoutException("Map transfer stalled");
			return reply;
		} finally {
			awaiting = null;
		}
	}

	private static final class Offer {
		final String id;
		final String extension;
		final byte[] content;
		final byte[] digest;

		Offer(String id, String extension, byte[] content) {
			this.id = id;
			this.extension = extension;
			this.content = content;
			this.digest = newDigest().digest(content);
		}

		MapTransferPacket answer(MapTransferPacket request) {
			int offset = request.getOffset();
			if (offset == MapTransferPacket.INFO) return request.reply(content.length, extension, digest);
			if (offset >= content.length) return request.unavailable();
			int end = Math.min(content.length, offset + MapTransferPacket.CHUNK_SIZE);
			return request.reply(content.length, extension, Arrays.copyOfRange(content, offset, end));
		}
	}
}
