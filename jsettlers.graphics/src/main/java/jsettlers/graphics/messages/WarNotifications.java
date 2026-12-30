package jsettlers.graphics.messages;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jsettlers.common.menu.messages.IMessage;

/** Mobile attack history. Readers keep a stable list while new attacks arrive. */
public final class WarNotifications {
	private volatile List<IMessage> entries = Collections.emptyList();
	private volatile boolean unread;

	public synchronized void add(IMessage attack) {
		List<IMessage> updated = new ArrayList<>(entries.size() + 1);
		updated.add(attack);
		updated.addAll(entries);
		entries = Collections.unmodifiableList(updated);
		unread = true;
	}

	public List<IMessage> currentEntries() {
		return entries;
	}

	public boolean hasUnread() {
		return unread;
	}

	public void markRead() {
		unread = false;
	}

	public synchronized void clear() {
		entries = Collections.emptyList();
		unread = false;
	}
}
