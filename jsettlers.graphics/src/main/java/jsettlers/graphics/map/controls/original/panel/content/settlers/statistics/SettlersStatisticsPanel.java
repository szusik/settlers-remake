/*
 * Copyright (c) 2015 - 2017
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"),
 * to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense,
 * and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER
 * DEALINGS IN THE SOFTWARE.
 */
package jsettlers.graphics.map.controls.original.panel.content.settlers.statistics;

import go.graphics.GLDrawContext;
import go.graphics.text.EFontSize;
import jsettlers.common.action.Action;
import jsettlers.common.images.ImageLink;
import jsettlers.common.movable.EMovableType;
import jsettlers.common.player.IInGamePlayer;
import jsettlers.common.player.ISettlerInformation;
import jsettlers.graphics.action.ActionFireable;
import jsettlers.graphics.action.ExecutableAction;
import jsettlers.graphics.map.controls.original.panel.content.AbstractContentProvider;
import jsettlers.graphics.map.controls.original.panel.content.ESecondaryTabType;
import jsettlers.graphics.map.controls.original.panel.content.updaters.UiContentUpdater.IUiContentReceiver;
import jsettlers.graphics.map.controls.original.panel.content.updaters.UiPlayerDependingContentUpdater;
import jsettlers.graphics.map.draw.ImageProvider;
import jsettlers.graphics.ui.Button;
import jsettlers.graphics.ui.Label;
import jsettlers.graphics.ui.UIElement;
import jsettlers.graphics.ui.UIPanel;
import jsettlers.graphics.ui.layout.StatisticLayoutRomans;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * The ingame settler statistics panel
 *
 * @author codingberlin
 * @author nptr
 * @author Andreas Eberle
 */
public class SettlersStatisticsPanel extends AbstractContentProvider implements IUiContentReceiver<ISettlerInformation> {

	private static final Set<EMovableType> OTHER_WORKERS = EnumSet.of(
		EMovableType.PIG_FARMER, EMovableType.DOCKWORKER,
		EMovableType.FARMER, EMovableType.LUMBERJACK,
		EMovableType.SAWMILLER, EMovableType.FISHERMAN,
		EMovableType.WATERWORKER, EMovableType.BAKER,
		EMovableType.MINER,EMovableType.SLAUGHTERER,
		EMovableType.MILLER, EMovableType.SMITH,
		EMovableType.FORESTER, EMovableType.MELTER,
		EMovableType.WINEGROWER, EMovableType.CHARCOAL_BURNER,
		EMovableType.STONECUTTER, EMovableType.BREWER,
		EMovableType.RICE_FARMER, EMovableType.DISTILLER,
		EMovableType.ALCHEMIST, EMovableType.MEAD_BREWER);

	private UIPanel panel;
	private Consumer<Set<EMovableType>> selectVisibleWorkers;
	private final UiPlayerDependingContentUpdater<ISettlerInformation> uiContentUpdater = new UiPlayerDependingContentUpdater<>(IInGamePlayer::getSettlerInformation);
	private IInGamePlayer player;

	public SettlersStatisticsPanel() {
		uiContentUpdater.addListener(this);
	}

	public void setPlayer(IInGamePlayer player) {
		StatisticLayoutRomans layout = new StatisticLayoutRomans(null, player.getCivilisation());
		panel = layout._root;
		bindWorkerTile(layout.bearer, layout.bearerCount, EnumSet.of(EMovableType.BEARER));
		bindWorkerTile(layout.digger, layout.diggerCount, EnumSet.of(EMovableType.DIGGER));
		bindWorkerTile(layout.builder, layout.builderCount, EnumSet.of(EMovableType.BRICKLAYER));
		bindWorkerTile(layout.otherWorkers, layout.otherWorkerCount, OTHER_WORKERS);
		bindWorkerTile(layout.geologist, layout.geologistCount, EnumSet.of(EMovableType.GEOLOGIST));
		bindWorkerTile(layout.thief, layout.thiefCount, EnumSet.of(EMovableType.THIEF));
		bindWorkerTile(layout.pioneer, layout.pioneerCount, EnumSet.of(EMovableType.PIONEER));
		this.player = player;
		uiContentUpdater.updatePlayer(player);
	}

	public void setWorkerSelectionHandler(Consumer<Set<EMovableType>> handler) {
		selectVisibleWorkers = handler;
	}

	private void bindWorkerTile(Button icon, NamedLabel count, Set<EMovableType> types) {
		Action action = new WorkerTileClick(() -> selectVisibleWorkers.accept(types));
		icon.setAction(action);
		count.clickAction = action;
	}

	public static final class WorkerTileClick extends ExecutableAction {
		private final Runnable selectWorkers;

		private WorkerTileClick(Runnable selectWorkers) {
			this.selectWorkers = selectWorkers;
		}

		@Override
		public void execute() {
			selectWorkers.run();
		}
	}

	@Override
	public UIPanel getPanel() {
		return panel;
	}

	@Override
	public ESecondaryTabType getTabs() {
		return ESecondaryTabType.SETTLERS;
	}

	private static String getMovableCountAsString(ISettlerInformation settlerInformation, EMovableType type) {
		return String.valueOf(settlerInformation.getMovableCount(type));
	}

	@Override
	public void update(ISettlerInformation settlerInformation) {
		int soldierCount = calculateSoldiersCount(settlerInformation);
		int genericWorker = calculateMovableCount(settlerInformation, OTHER_WORKERS);
		int civilianCount = calculateCiviliansCount(settlerInformation, genericWorker);

		for (UIElement element : panel.getChildren()) {
			if (element instanceof NamedLabel) {
				NamedLabel label = (NamedLabel) element;
				String name = label.getName();

				switch (name) {
				case "stat_beds":
					label.setText(Integer.toString(player.getBedInformation().getTotalBedAmount())); // there is not concept of "beds" yet
					break;
				case "stat_civilian":
					label.setText(String.valueOf(civilianCount));
					break;
				case "stat_total":
					label.setText(String.valueOf(civilianCount + soldierCount));
					break;
				case "stat_soldier":
					label.setText(String.valueOf(soldierCount));
					break;
				case "stat_bearer":
					label.setText(getMovableCountAsString(settlerInformation, EMovableType.BEARER));
					break;
				case "stat_digger":
					label.setText(getMovableCountAsString(settlerInformation, EMovableType.DIGGER));
					break;
				case "stat_builder":
					label.setText(getMovableCountAsString(settlerInformation, EMovableType.BRICKLAYER));
					break;
				case "stat_other":
					label.setText(String.valueOf(genericWorker));
					break;
				case "stat_swordsman": {
					int count = calculateMovableCount(settlerInformation, EMovableType.SWORDSMEN);
					label.setText(String.valueOf(count));
					break;
				}
				case "stat_bowman": {
					int count = calculateMovableCount(settlerInformation, EMovableType.BOWMEN);
					label.setText(String.valueOf(count));
					break;
				}
				case "stat_pikeman": {
					int count = calculateMovableCount(settlerInformation, EMovableType.PIKEMEN);
					label.setText(String.valueOf(count));
					break;
				}
				case "stat_mage":
					label.setText(getMovableCountAsString(settlerInformation, EMovableType.MAGE));
					break;
				case "stat_geo":
					label.setText(getMovableCountAsString(settlerInformation, EMovableType.GEOLOGIST));
					break;
				case "stat_thief":
					label.setText(getMovableCountAsString(settlerInformation, EMovableType.THIEF));
					break;
				case "stat_pioneer":
					label.setText(getMovableCountAsString(settlerInformation, EMovableType.PIONEER));
					break;
				case "stat_animals":
					label.setText(getMovableCountAsString(settlerInformation, EMovableType.DONKEY));
					break;
				}
			}
		}
	}

	private int calculateSoldiersCount(ISettlerInformation settlerInformation) {
		return calculateMovableCount(settlerInformation,
				EMovableType.SWORDSMAN_L1, EMovableType.SWORDSMAN_L2,
				EMovableType.SWORDSMAN_L3, EMovableType.BOWMAN_L1,
				EMovableType.BOWMAN_L2, EMovableType.BOWMAN_L3,
				EMovableType.PIKEMAN_L1,EMovableType.PIKEMAN_L2,
				EMovableType.PIKEMAN_L3, EMovableType.MAGE);
	}

	private int calculateCiviliansCount(ISettlerInformation settlerInformation, int genericWorker) {
		return genericWorker + calculateMovableCount(settlerInformation, EMovableType.BEARER, EMovableType.DIGGER, EMovableType.BRICKLAYER);
	}


	private int calculateMovableCount(ISettlerInformation settlerInformation, Set<EMovableType> movableTypes) {
		return movableTypes.stream().mapToInt(settlerInformation::getMovableCount).sum();
	}

	private int calculateMovableCount(ISettlerInformation settlerInformation, EMovableType... movableTypes) {
		return Stream.of(movableTypes).mapToInt(settlerInformation::getMovableCount).sum();
	}

	@Override
	public void contentShowing(ActionFireable actionFireable) {
		uiContentUpdater.start();
	}

	@Override
	public void contentHiding(ActionFireable actionFireable, AbstractContentProvider nextContent) {
		uiContentUpdater.stop();
	}

	public static final class SettlerIcon extends Button {
		public SettlerIcon(ImageLink image, String description) {
			super(image, description);
		}

		@Override
		protected void drawBackground(GLDrawContext gl) {
			drawAtRect(gl, ImageProvider.getInstance().getHighResolutionGuiImage(getBackgroundImage()), getPosition());
		}
	}

	public static class NamedLabel extends Label {
		private final String name;
		private Action clickAction;

		public NamedLabel(String name) {
			super("0", EFontSize.NORMAL);
			this.name = name;
		}

		@Override
		public Optional<Action> getAction(float relativeX, float relativeY) {
			return Optional.ofNullable(clickAction);
		}

		public String getName() {
			return this.name;
		}
	}
}
