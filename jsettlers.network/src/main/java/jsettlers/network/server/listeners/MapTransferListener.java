package jsettlers.network.server.listeners;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import jsettlers.network.NetworkConstants.ENetworkKey;
import jsettlers.network.common.packets.MapTransferPacket;
import jsettlers.network.infrastructure.channel.GenericDeserializer;
import jsettlers.network.infrastructure.channel.listeners.PacketChannelListener;
import jsettlers.network.server.db.IDBFacade;
import jsettlers.network.server.match.EPlayerState;
import jsettlers.network.server.match.Match;
import jsettlers.network.server.match.Player;

/** Relay only solicited chunks from the advertised host. Never open a client-supplied path. */
public final class MapTransferListener extends PacketChannelListener<MapTransferPacket> {
	private final Player player;
	private final Relay relay;

	public MapTransferListener(Player player, Relay relay) {
		super(ENetworkKey.MAP_TRANSFER, new GenericDeserializer<>(MapTransferPacket.class));
		this.player = player;
		this.relay = relay;
	}

	@Override
	protected void receivePacket(ENetworkKey key, MapTransferPacket packet) {
		relay.route(player, packet);
	}

	public static final class Relay {
		private final IDBFacade database;
		// At most one outstanding chunk per downloader, even if a host stalls.
		private final Map<Player, MapTransferPacket> pending = new HashMap<>();

		public Relay(IDBFacade database) {
			this.database = database;
		}

		public synchronized void disconnect(Player player) {
			pending.remove(player);
		}

		private void route(Player sender, MapTransferPacket packet) {
			Match match = database.getMatchById(packet.getMatch());
			if (packet.isRequest()) {
				if (sender.getState() != EPlayerState.LOGGED_IN || match == null || !match.canTransferMap()) {
					sender.sendPacket(ENetworkKey.MAP_TRANSFER, packet.unavailable());
					return;
				}
				synchronized (this) {
					pending.put(sender, packet);
				}
				match.getHost().sendPacket(ENetworkKey.MAP_TRANSFER, packet);
			} else if (match != null && match.getHost() == sender) {
				Player target = takeRecipient(packet);
				if (target != null && target.getState() == EPlayerState.LOGGED_IN) {
					target.sendPacket(ENetworkKey.MAP_TRANSFER, match.canTransferMap() ? packet : packet.unavailable());
				}
			}
		}

		private synchronized Player takeRecipient(MapTransferPacket reply) {
			Iterator<Map.Entry<Player, MapTransferPacket>> entries = pending.entrySet().iterator();
			while (entries.hasNext()) {
				Map.Entry<Player, MapTransferPacket> entry = entries.next();
				MapTransferPacket request = entry.getValue();
				if (request.getToken() == reply.getToken() && request.getOffset() == reply.getOffset()
						&& request.getMatch().equals(reply.getMatch())) {
					Player player = entry.getKey();
					entries.remove();
					return player;
				}
			}
			return null;
		}
	}
}
