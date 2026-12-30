package jsettlers.graphics.messages;

import java.util.ArrayList;
import java.util.List;

import jsettlers.common.buildings.IBuilding;
import jsettlers.common.menu.messages.EMessageType;
import jsettlers.common.menu.messages.IMessage;

public final class BuildingNotifications {
	private static final int MAX_ENTRIES = 40;
	private final List<Entry> entries = new ArrayList<>();

	public synchronized boolean add(IMessage message) {
		IBuilding building = message.getSourceBuilding();
		String label = message.getMessageLabel();
		boolean commandResult = message.getType() == EMessageType.BUILDING_STATUS;
		if (commandResult) {
			entries.removeIf(entry -> entry.building == building && entry.commandResult);
		} else {
			for (Entry entry : entries) {
				if (entry.building == building && entry.label.equals(label)) {
					return false;
				}
			}
		}

		entries.add(0, new Entry(building, label, commandResult));
		if (entries.size() > MAX_ENTRIES) {
			entries.remove(entries.size() - 1);
		}
		return true;
	}

	public synchronized boolean hasUnread() {
		removeResolvedEntries();
		for (Entry entry : entries) {
			if (entry.unread) {
				return true;
			}
		}
		return false;
	}

	public synchronized void markRead() {
		for (Entry entry : entries) {
			entry.unread = false;
		}
	}

	private void removeResolvedEntries() {
		entries.removeIf(entry -> entry.building.isDestroyed() || (!entry.commandResult && !entry.building.cannotWork()));
	}

	public synchronized List<Entry> currentEntries() {
		removeResolvedEntries();
		return new ArrayList<>(entries);
	}

	public synchronized void clear() {
		entries.clear();
	}

	public static final class Entry {
		private final IBuilding building;
		private final String label;
		private final boolean commandResult;
		private boolean unread = true;

		private Entry(IBuilding building, String label, boolean commandResult) {
			this.building = building;
			this.label = label;
			this.commandResult = commandResult;
		}

		public IBuilding getBuilding() {
			return building;
		}

		public String getLabel() {
			return label;
		}
	}
}
