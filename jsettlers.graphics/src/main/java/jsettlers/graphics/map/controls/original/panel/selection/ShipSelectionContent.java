/*******************************************************************************
 * Copyright (c) 2017 - 2018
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

import java.util.ArrayList;
import java.util.List;

import go.graphics.GLDrawContext;
import go.graphics.text.EFontSize;
import go.graphics.text.TextDrawer;
import jsettlers.common.action.Action;
import jsettlers.common.action.EActionType;
import jsettlers.common.images.EImageLinkType;
import jsettlers.common.images.ImageLink;
import jsettlers.common.images.OriginalImageLink;
import jsettlers.common.material.EMaterialType;
import jsettlers.common.movable.EMovableType;
import jsettlers.common.movable.IGraphicsCargoShip;
import jsettlers.common.movable.IGraphicsFerry;
import jsettlers.common.movable.IGraphicsMovable;
import jsettlers.common.player.ECivilisation;
import jsettlers.common.position.FloatRectangle;
import jsettlers.common.selectable.ISelectable;
import jsettlers.common.selectable.ISelectionSet;
import jsettlers.graphics.localization.Labels;
import jsettlers.graphics.map.draw.ECommonLinkType;
import jsettlers.graphics.map.draw.ImageLinkMap;
import jsettlers.graphics.map.draw.ImageProvider;
import jsettlers.graphics.ui.LabeledButton;
import jsettlers.graphics.ui.UIPanel;

public class ShipSelectionContent extends AbstractSelectionContent {

	private static final EMovableType[] shiptypes = new EMovableType[] {
			EMovableType.FERRY,
			EMovableType.CARGO_SHIP,
	};

	/**
	 * Rows of selectables
	 */
	public static int ROWS = 10;

	private final UIPanel panel;

	public ShipSelectionContent(ISelectionSet selection) {
		panel = new UIPanel();

		SoldierSelectionContent.addRowsToPanel(panel, selection, shiptypes);

		panel.addChild(new ShipLoadPanel(selection), .05f, .42f, .95f, .79f);

		UIPanel kill = new LabeledButton(Labels.getString("kill"), new Action(EActionType.DESTROY));
		panel.addChild(kill, .1f, .3f, .9f, .4f);

		if(selection.getMovableCount(EMovableType.FERRY, null) > 0) {
			UIPanel unload = new LabeledButton(Labels.getString("unload"), new Action(EActionType.UNLOAD_FERRIES));
			panel.addChild(unload, .1f, .1f, .9f, .2f);
		}
	}

	@Override
	public UIPanel getPanel() {
		return panel;
	}

	/**
	 * Shows what every selected ship carries: the passengers of a ferry and the cargo stacks of a cargo ship. It reads the ships each frame, so it follows loading and unloading.
	 */
	private static final class ShipLoadPanel extends UIPanel {
		private static final ImageLink FREE_SLOT = new OriginalImageLink(EImageLinkType.GUI, 3, 45, 0);
		private static final int STACK_SIZE = 8; // the logic's Constants.STACK_SIZE, which this module cannot see
		private static final int MAX_ROWS = 5;
		private static final float SETTLER_ICON_ASPECT = 22f / 36;

		private final ISelectionSet selection;

		private ShipLoadPanel(ISelectionSet selection) {
			this.selection = selection;
		}

		@Override
		public void drawAt(GLDrawContext gl) {
			List<ISelectable> ships = new ArrayList<>();
			for (ISelectable selectable : selection) {
				if (selectable instanceof IGraphicsFerry || selectable instanceof IGraphicsCargoShip) {
					ships.add(selectable);
				}
			}
			if (ships.isEmpty()) {
				return;
			}

			FloatRectangle position = getPosition();
			float rowHeight = position.getHeight() / MAX_ROWS;
			boolean overflow = ships.size() > MAX_ROWS;
			int shownShips = overflow ? MAX_ROWS - 1 : ships.size();
			TextDrawer drawer = gl.getTextDrawer(EFontSize.SMALL);

			for (int i = 0; i < shownShips; i++) {
				float top = position.getMaxY() - i * rowHeight;
				ISelectable ship = ships.get(i);
				if (ship instanceof IGraphicsFerry) {
					drawFerryRow(gl, drawer, (IGraphicsFerry) ship, position.getMinX(), top - rowHeight, position.getWidth(), rowHeight);
				} else {
					drawCargoRow(gl, drawer, (IGraphicsCargoShip) ship, position.getMinX(), top - rowHeight, position.getWidth(), rowHeight);
				}
			}

			if (overflow) {
				String more = "+" + (ships.size() - shownShips);
				float bottom = position.getMaxY() - MAX_ROWS * rowHeight;
				drawer.drawString(position.getMinX(), bottom + (rowHeight - drawer.getHeight(more)) / 2, more);
			}
		}

		private static void drawFerryRow(GLDrawContext gl, TextDrawer drawer, IGraphicsFerry ferry, float left, float bottom, float width, float height) {
			List<EMovableType> passengers = new ArrayList<>();
			for (Object passenger : ferry.getPassengers().toArray()) { // the game changes this list on another thread
				if (passenger != null) {
					passengers.add(((IGraphicsMovable) passenger).getMovableType());
				}
			}

			ECivilisation civilisation = ferry.getPlayer().getCivilisation();
			float slotWidth = width * .8f / IGraphicsFerry.MAX_NUMBER_OF_PASSENGERS;
			float iconHeight = Math.min(height * .95f, slotWidth / SETTLER_ICON_ASPECT);
			float iconWidth = iconHeight * SETTLER_ICON_ASPECT;
			float freeSize = Math.min(slotWidth, height) * .6f;

			for (int slot = 0; slot < IGraphicsFerry.MAX_NUMBER_OF_PASSENGERS; slot++) {
				float slotCenter = left + (slot + .5f) * slotWidth;
				if (slot < passengers.size()) {
					ImageLink image = ImageLinkMap.get(civilisation, ECommonLinkType.SETTLER_GUI, passengers.get(slot));
					if (image != null) {
						drawImage(gl, image, slotCenter - iconWidth / 2, bottom + (height - iconHeight) / 2, iconWidth, iconHeight);
					}
				} else {
					drawImage(gl, FREE_SLOT, slotCenter - freeSize / 2, bottom + (height - freeSize) / 2, freeSize, freeSize);
				}
			}

			String count = passengers.size() + "/" + IGraphicsFerry.MAX_NUMBER_OF_PASSENGERS;
			drawer.drawString(left + width * .82f, bottom + (height - drawer.getHeight(count)) / 2, count);
		}

		private static void drawCargoRow(GLDrawContext gl, TextDrawer drawer, IGraphicsCargoShip ship, float left, float bottom, float width, float height) {
			int stacks = ship.getNumberOfCargoStacks();
			if (stacks <= 0) {
				return;
			}
			float cellWidth = width / stacks;
			float iconSize = Math.min(height * .9f, cellWidth * .5f);

			for (int stack = 0; stack < stacks; stack++) {
				float cellLeft = left + stack * cellWidth;
				int cargoCount = ship.getCargoCount(stack);
				EMaterialType material = cargoCount > 0 ? ship.getCargoType(stack) : null; // an unloaded stack keeps its old type
				float size = material != null ? iconSize : iconSize * .6f;
				drawImage(gl, material != null ? material.getIcon() : FREE_SLOT, cellLeft + (iconSize - size) / 2, bottom + (height - size) / 2, size, size);

				String count = cargoCount + "/" + STACK_SIZE;
				drawer.drawString(cellLeft + iconSize + cellWidth * .05f, bottom + (height - drawer.getHeight(count)) / 2, count);
			}
		}

		private static void drawImage(GLDrawContext gl, ImageLink link, float x, float y, float width, float height) {
			ImageProvider.getInstance().getImage(link, width, height).drawImageAtRect(gl, x, y, width, height, 1);
		}
	}
}
