package jsettlers.graphics.map.controls.original.panel.content.notifications;

import java.util.List;

import go.graphics.GLDrawContext;
import go.graphics.text.EFontSize;
import go.graphics.text.TextDrawer;
import jsettlers.common.action.Action;
import jsettlers.common.action.SelectBuildingAction;
import jsettlers.common.menu.messages.IMessage;
import jsettlers.graphics.action.ActionFireable;
import jsettlers.graphics.action.ExecutableAction;
import jsettlers.graphics.localization.Labels;
import jsettlers.graphics.map.controls.original.panel.content.AbstractContentProvider;
import jsettlers.graphics.map.controls.original.panel.content.RowListPanel;
import jsettlers.graphics.messages.BuildingNotifications;
import jsettlers.graphics.messages.BuildingNotifications.Entry;
import jsettlers.graphics.ui.Label;
import jsettlers.graphics.ui.LabeledButton;
import jsettlers.graphics.ui.UIPanel;

/**
 * Collects the warnings buildings send, like a farm that has no space to plant or a stonecutter that finds no more stone. A click on a warning selects its building.
 * <p>
 * Work warnings are dropped when the building can work again. Command results remain until replaced or cleared.
 */
public class BuildingNotificationsContent extends AbstractContentProvider {
	private static final int ROWS_PER_PAGE = 5;

	private final BuildingNotifications notifications = new BuildingNotifications();
	private final UIPanel panel = new UIPanel();
	private volatile boolean showing = false;
	private volatile boolean unread = false;

	public BuildingNotificationsContent() {
		panel.addChild(new Label(Labels.getString("building_notifications_title"), EFontSize.NORMAL), 0, .93f, 1, 1);
		panel.addChild(new NotificationList(), .04f, .13f, .96f, .92f);
		panel.addChild(new LabeledButton(Labels.getString("building_notifications_clear"), new ExecutableAction() {
			@Override
			public void execute() {
				clear();
			}
		}), .1f, .02f, .9f, .1f);
	}

	/**
	 * Adds a building notification, deduplicating work warnings and replacing the previous command result.
	 */
	public synchronized void add(IMessage message) {
		if (notifications.add(message) && !showing) {
			unread = true;
		}
	}

	/**
	 * @return true if there are warnings the user has not looked at yet.
	 */
	public boolean hasUnread() {
		if (unread && notifications.currentEntries().isEmpty()) {
			unread = false;
		}
		return unread;
	}

	private synchronized void clear() {
		notifications.clear();
		unread = false;
	}

	@Override
	public UIPanel getPanel() {
		return panel;
	}

	@Override
	public void contentShowing(ActionFireable actionFireable) {
		showing = true;
		unread = false;
	}

	@Override
	public void contentHiding(ActionFireable actionFireable, AbstractContentProvider nextContent) {
		showing = false;
	}

	private final class NotificationList extends RowListPanel<Entry> {
		private NotificationList() {
			super(ROWS_PER_PAGE);
		}

		@Override
		protected List<Entry> getItems() {
			return notifications.currentEntries();
		}

		@Override
		protected void drawRow(GLDrawContext gl, Entry entry, int index, float left, float bottom, float width, float height) {
			float top = bottom + height;
			TextDrawer nameDrawer = gl.getTextDrawer(EFontSize.NORMAL);
			String name = Labels.getName(entry.getBuilding().getBuildingVariant().getType());
			float nameHeight = drawWrapped(nameDrawer, name, left, top, width, 1, TEXT_COLOR);
			drawWrapped(gl.getTextDrawer(EFontSize.SMALL), Labels.getString(entry.getLabel()), left, top - nameHeight, width, 3, SECONDARY_TEXT_COLOR);
		}

		@Override
		protected Action getRowAction(Entry entry) {
			return new SelectBuildingAction(entry.getBuilding());
		}

		@Override
		protected String getEmptyText() {
			return Labels.getString("building_notifications_empty");
		}
	}
}
