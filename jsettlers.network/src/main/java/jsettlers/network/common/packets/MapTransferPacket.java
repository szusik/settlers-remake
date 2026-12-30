package jsettlers.network.common.packets;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Objects;

import jsettlers.network.infrastructure.channel.packet.Packet;

/** A pull request or its reply. Offset -1 asks for metadata before any file bytes. */
public final class MapTransferPacket extends Packet {
	public static final int CHUNK_SIZE = 64 * 1024;
	public static final int MAX_SIZE = 16 * 1024 * 1024;
	public static final int INFO = -1;
	private String match;
	private long token;
	private int offset;
	private int size; // -1 request, 0 unavailable, positive response
	private String extension = "";
	private byte[] data = new byte[0];

	public MapTransferPacket() {
	}

	public MapTransferPacket(String match, long token, int offset) {
		this.match = match;
		this.token = token;
		this.offset = offset;
		this.size = -1;
	}

	public MapTransferPacket reply(int size, String extension, byte[] data) {
		MapTransferPacket result = new MapTransferPacket(match, token, offset);
		result.size = size;
		result.extension = extension;
		result.data = data;
		return result;
	}

	public MapTransferPacket unavailable() {
		return reply(0, "", new byte[0]);
	}

	public boolean isRequest() { return size == -1; }
	public String getMatch() { return match; }
	public long getToken() { return token; }
	public int getOffset() { return offset; }
	public int getSize() { return size; }
	public String getExtension() { return extension; }
	public byte[] getData() { return data; }

	@Override
	public void serialize(DataOutputStream out) throws IOException {
		out.writeUTF(match);
		out.writeLong(token);
		out.writeInt(offset);
		out.writeInt(size);
		out.writeUTF(extension);
		out.writeInt(data.length);
		out.write(data);
	}

	@Override
	public void deserialize(DataInputStream in) throws IOException {
		match = in.readUTF();
		token = in.readLong();
		offset = in.readInt();
		size = in.readInt();
		extension = in.readUTF();
		int length = in.readInt();
		if (match.length() > 256 || extension.length() > 8 || size < -1 || size > MAX_SIZE
				|| offset < INFO || offset >= MAX_SIZE || (offset >= 0 && offset % CHUNK_SIZE != 0)) {
			throw new IOException("Invalid map transfer header");
		}
		int expected = size <= 0 ? 0 : offset == INFO ? 32 : Math.min(CHUNK_SIZE, size - offset);
		if (length < 0 || length != expected || (size > 0 && offset >= size)) {
			throw new IOException("Invalid map transfer length");
		}
		data = new byte[length];
		in.readFully(data);
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof MapTransferPacket)) return false;
		MapTransferPacket other = (MapTransferPacket) obj;
		return token == other.token && offset == other.offset && size == other.size
				&& Objects.equals(match, other.match) && extension.equals(other.extension) && Arrays.equals(data, other.data);
	}

	@Override
	public int hashCode() {
		return Objects.hash(match, token, offset, size, extension, Arrays.hashCode(data));
	}
}
