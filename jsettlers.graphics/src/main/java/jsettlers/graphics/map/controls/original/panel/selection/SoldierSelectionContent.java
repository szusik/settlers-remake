/*******************************************************************************
 * Copyright (c) 2015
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
 *******************************************************************************/
package jsettlers.graphics.map.controls.original.panel.selection;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import go.graphics.GLDrawContext;

import go.graphics.text.EFontSize;
import jsettlers.common.action.EActionType;
import jsettlers.common.menu.SelectionGroupState;
import jsettlers.common.movable.EMovableType;
import jsettlers.common.player.IPlayer;
import jsettlers.common.selectable.ISelectable;
import jsettlers.common.selectable.ISelectionSet;
import jsettlers.common.action.Action;
import jsettlers.graphics.action.ExecutableAction;
import jsettlers.graphics.localization.Labels;
import jsettlers.graphics.ui.LabeledButton;
import jsettlers.graphics.ui.UIPanel;

public class SoldierSelectionContent extends AbstractSelectionContent {

	private static final EMovableType[] soldiertypes = new EMovableType[] {
			EMovableType.SWORDSMAN_L1,
			EMovableType.SWORDSMAN_L2,
			EMovableType.SWORDSMAN_L3,
			EMovableType.PIKEMAN_L1,
			EMovableType.PIKEMAN_L2,
			EMovableType.PIKEMAN_L3,
			EMovableType.BOWMAN_L1,
			EMovableType.BOWMAN_L2,
			EMovableType.BOWMAN_L3,
	};

	/**
	 * Rows of selectables
	 */
	public static int ROWS = 10;

	private final UIPanel panel;
	private final ISelectionSet selection;
	private final LabeledButton forceMove;

	public SoldierSelectionContent(ISelectionSet selection, SoldierSelectionContent previous, SelectionGroupState groups) {
		this.selection = selection;
		panel = new UIPanel();

		float forceMoveTop = .36f;
		float rowsTop = .95f;
		addRowsToPanel(panel, selection, soldiertypes, rowsTop, (rowsTop - forceMoveTop) / soldiertypes.length);

		forceMove = new LabeledButton(Labels.getString("force_move"), null, EFontSize.SMALL) {
			@Override
			protected String getText() {
				return (isActive() ? "[x] " : "[ ] ") + super.getText();
			}
		};
		forceMove.setAction(new ExecutableAction() {
			@Override
			public void execute() {
				forceMove.setActive(!forceMove.isActive());
			}
		});
		forceMove.setActive(previous != null && previous.isForceMoveEnabled() && isSubsetOf(previous.selection));
		panel.addChild(forceMove, .1f, .27f, .9f, forceMoveTop);

		UIPanel kill = new LabeledButton(Labels.getString("kill"), new Action(EActionType.DESTROY));
		UIPanel stop = new LabeledButton(Labels.getString("stop"), new Action(EActionType.STOP_WORKING));

		panel.addChild(kill, .1f, .18f, .5f, .27f);
		panel.addChild(stop, .5f, .18f, .9f, .27f);
		panel.addChild(new GroupButton("save_as_group", () -> {
			int number = groups.getNextGroupNumber();
			return number == 0 ? null : number;
		}, groups::saveSelection), .1f, .1f, .9f, .18f);
		panel.addChild(new GroupButton("remove_group", groups::getActiveGroup, groups::removeActiveGroup),
				.1f, .02f, .9f, .1f);
	}

	private static final class GroupButton extends LabeledButton {
		private final String label;
		private final Supplier<Integer> number;

		private GroupButton(String label, Supplier<Integer> number, Runnable action) {
			super("", new ExecutableAction() {
				@Override
				public void execute() {
					action.run();
				}
			}, EFontSize.SMALL);
			this.label = label;
			this.number = number;
		}

		@Override
		protected String getText() {
			return Labels.getString(label, number.get());
		}

		@Override
		public void drawAt(GLDrawContext gl) {
			if (number.get() != null) {
				super.drawAt(gl);
			}
		}

		@Override
		public Optional<Action> getAction(float relativeX, float relativeY) {
			return number.get() == null ? Optional.empty() : super.getAction(relativeX, relativeY);
		}
	}

	public boolean isForceMoveEnabled() {
		return forceMove.isActive();
	}

	private boolean isSubsetOf(ISelectionSet previous) {
		for (ISelectable soldier : selection) {
			if (!previous.contains(soldier)) {
				return false;
			}
		}
		return true;
	}

	public static void addRowsToPanel(UIPanel panel, ISelectionSet selection, EMovableType[] types) {
		float rowHeight = 1f / ROWS;

		addRowsToPanel(panel, selection, types, rowHeight * (ROWS - 1), rowHeight);
	}

	private static void addRowsToPanel(UIPanel panel, ISelectionSet selection, EMovableType[] types,
			float top, float rowHeight) {
		int rowIndex = 0;
		for (int i = 0; i < types.length; i++) {
			EMovableType type = types[i];
			Map<IPlayer, Integer> playerStatistic = new HashMap<>();
			int count = selection.getMovableCount(type, playerStatistic);

			Map.Entry<IPlayer, Integer> bestEntry = null;
			Iterator<Map.Entry<IPlayer, Integer>> iter = playerStatistic.entrySet().iterator();
			while(iter.hasNext()) {
				Map.Entry<IPlayer, Integer> currEntry = iter.next();

				if(bestEntry == null || bestEntry.getValue() < currEntry.getValue()) bestEntry = currEntry;
			}

			if (count > 0) {
				SelectionRow row = new SelectionRow(bestEntry.getKey(), type, count, selection);
				float rowTop = top - rowIndex * rowHeight;
				panel.addChild(row, .1f, rowTop - rowHeight, .9f, rowTop);
				rowIndex++;
			}
		}

	}

	@Override
	public UIPanel getPanel() {
		return panel;
	}

}
