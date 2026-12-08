package jsettlers.graphics.map.controls.original.panel.content.buildqueue;

import java.util.Collections;
import java.util.List;

import go.graphics.GLDrawContext;
import go.graphics.text.EFontSize;
import go.graphics.text.TextDrawer;
import jsettlers.common.action.Action;
import jsettlers.common.action.SelectBuildingAction;
import jsettlers.common.buildings.BuildQueueEntry;
import jsettlers.common.buildings.IBuilding;
import jsettlers.common.images.ImageLink;
import jsettlers.common.player.IInGamePlayer;
import jsettlers.graphics.localization.Labels;
import jsettlers.graphics.map.controls.original.panel.content.AbstractContentProvider;
import jsettlers.graphics.map.controls.original.panel.content.RowListPanel;
import jsettlers.graphics.map.draw.ImageProvider;
import jsettlers.graphics.ui.Label;
import jsettlers.graphics.ui.UIPanel;

/**
 * Lists the buildings of the player that are under construction, in the order they get built: high priority buildings get their materials first and stopped ones are not worked on. A click on a
 * building selects it.
 */
public class BuildQueueContent extends AbstractContentProvider {
	private static final int ROWS_PER_PAGE = 7;
	private static final long REFRESH_INTERVAL_MS = 500;

	private final UIPanel panel = new UIPanel();
	private IInGamePlayer player;
	private List<BuildQueueEntry> queue = Collections.emptyList();
	private long lastRefresh = 0;

	public BuildQueueContent() {
		panel.addChild(new Label(Labels.getString("build_queue"), EFontSize.NORMAL), 0, .93f, 1, 1);
		panel.addChild(new BuildQueueList(), .04f, .02f, .96f, .92f);
	}

	public void setPlayer(IInGamePlayer player) {
		this.player = player;
	}

	@Override
	public UIPanel getPanel() {
		return panel;
	}

	private synchronized List<BuildQueueEntry> currentQueue() {
		long now = System.currentTimeMillis();
		if (player != null && now - lastRefresh >= REFRESH_INTERVAL_MS) {
			queue = player.getBuildQueue();
			lastRefresh = now;
		}
		return queue;
	}

	private static String getStageText(BuildQueueEntry entry) {
		String stage;
		switch (entry.getStage()) {
		case LEVELLING:
			stage = Labels.getString("build_queue_levelling");
			break;
		case CONSTRUCTING:
			stage = Labels.getString("build_queue_constructing");
			break;
		default:
			stage = Labels.getString("build_queue_waiting_for_materials");
			break;
		}

		switch (entry.getBuilding().getPriority()) {
		case HIGH:
			return Labels.getString("build_queue_high_priority", stage);
		case STOPPED:
			return Labels.getString("build_queue_stopped");
		default:
			return stage;
		}
	}

	private final class BuildQueueList extends RowListPanel<BuildQueueEntry> {
		private BuildQueueList() {
			super(ROWS_PER_PAGE);
		}

		@Override
		protected List<BuildQueueEntry> getItems() {
			return currentQueue();
		}

		@Override
		protected void drawRow(GLDrawContext gl, BuildQueueEntry entry, int index, float left, float bottom, float width, float height) {
			IBuilding building = entry.getBuilding();
			float top = bottom + height;

			TextDrawer numberDrawer = gl.getTextDrawer(EFontSize.SMALL);
			String number = Integer.toString(index + 1);
			float numberWidth = numberDrawer.getWidth("00");
			numberDrawer.drawString(left, bottom + (height - numberDrawer.getHeight(number)) / 2, SECONDARY_TEXT_COLOR, number);

			float iconSize = Math.min(height * .9f, width * .25f);
			float iconLeft = left + numberWidth + width * .02f;
			ImageLink image = building.getBuildingVariant().getGuiImage();
			if (image != null) {
				ImageProvider.getInstance().getImage(image, iconSize, iconSize)
						.drawImageAtRect(gl, iconLeft, bottom + (height - iconSize) / 2, iconSize, iconSize, 1);
			}

			float textLeft = iconLeft + iconSize + width * .04f;
			float textWidth = left + width - textLeft;
			float nameHeight = drawWrapped(gl.getTextDrawer(EFontSize.NORMAL), Labels.getName(building.getBuildingVariant().getType()), textLeft, top, textWidth, 1, TEXT_COLOR);
			drawWrapped(gl.getTextDrawer(EFontSize.SMALL), getStageText(entry), textLeft, top - nameHeight, textWidth, 2, SECONDARY_TEXT_COLOR);
		}

		@Override
		protected Action getRowAction(BuildQueueEntry entry) {
			return new SelectBuildingAction(entry.getBuilding());
		}

		@Override
		protected String getEmptyText() {
			return Labels.getString("build_queue_empty");
		}
	}
}
