/*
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
 */

package jsettlers.main.android.gameplay.controlsmenu.selection.features;

import android.support.design.widget.Snackbar;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import jsettlers.common.action.Action;
import jsettlers.common.action.EActionType;
import jsettlers.common.action.IAction;
import jsettlers.common.buildings.IBuilding;
import jsettlers.common.images.ImageLink;
import jsettlers.common.movable.EShipType;
import jsettlers.graphics.localization.Labels;
import jsettlers.graphics.map.controls.original.panel.selection.BuildingState;
import jsettlers.logic.buildings.workers.DockyardBuilding;
import jsettlers.main.android.R;
import jsettlers.main.android.core.controls.ActionControls;
import jsettlers.main.android.core.controls.ActionListener;
import jsettlers.main.android.core.controls.DrawControls;
import jsettlers.main.android.core.controls.DrawListener;
import jsettlers.main.android.core.controls.TaskControls;
import jsettlers.main.android.core.resources.OriginalImageProvider;
import jsettlers.main.android.gameplay.customviews.InGameButton;
import jsettlers.main.android.gameplay.navigation.MenuNavigator;

/**
 * Created by Tom Pratt on 10/01/2017.
 */
public class DockFeature extends SelectionFeature implements DrawListener, ActionListener {
	private final ImageLink ferryImageLink = ImageLink.fromName("original_14_GUI_272", 0);
	private final ImageLink ferrySelectedImageLink = ImageLink.fromName("original_14_GUI_273", 0);
	private final ImageLink tradeShipImageLink = ImageLink.fromName("original_14_GUI_278", 0);
	private final ImageLink tradeShipSelectedImageLink = ImageLink.fromName("original_14_GUI_279", 0);
	private final ImageLink placeDockImageLink = ImageLink.fromName("original_3_GUI_390", 0);

	private final DrawControls drawControls;
	private final ActionControls actionControls;
	private final TaskControls taskControls;
	private final MenuNavigator menuNavigator;

	private final InGameButton placeDockButton;
	private final View ferryOption;
	private final View tradeShipOption;
	private final ImageView ferryImageView;
	private final ImageView tradeShipImageView;

	private EShipType currentOrderedShip = null;

	private Snackbar snackbar;

	public DockFeature(View view, IBuilding building, MenuNavigator menuNavigator, DrawControls drawControls, ActionControls actionControls, TaskControls taskControls) {
		super(view, building, menuNavigator);
		this.drawControls = drawControls;
		this.actionControls = actionControls;
		this.taskControls = taskControls;
		this.menuNavigator = menuNavigator;

		placeDockButton = (InGameButton) getView().findViewById(R.id.imageView_placeDock);
		placeDockButton.setVisibility(View.VISIBLE);
		placeDockButton.setOnClickListener(this::setDockClicked);
		OriginalImageProvider.get(placeDockImageLink).setAsImage(placeDockButton.getImageView());

		ferryOption = getView().findViewById(R.id.ship_option_ferry);
		ferryOption.setOnClickListener(v -> actionControls.fireAction(new Action(EActionType.MAKE_FERRY)));
		((TextView) getView().findViewById(R.id.ship_name_ferry)).setText(Labels.getName(EShipType.FERRY.movableType));
		ferryImageView = (ImageView) getView().findViewById(R.id.imageView_ferry);
		OriginalImageProvider.get(ferryImageLink).setAsImage(ferryImageView);

		tradeShipOption = getView().findViewById(R.id.ship_option_cargo);
		tradeShipOption.setOnClickListener(v -> actionControls.fireAction(new Action(EActionType.MAKE_CARGO_SHIP)));
		((TextView) getView().findViewById(R.id.ship_name_cargo)).setText(Labels.getName(EShipType.CARGO_SHIP.movableType));
		tradeShipImageView = (ImageView) getView().findViewById(R.id.imageView_tradeShip);
		OriginalImageProvider.get(tradeShipImageLink).setAsImage(tradeShipImageView);
	}

	@Override
	public void initialize(BuildingState buildingState) {
		super.initialize(buildingState);
		drawControls.addInfrequentDrawListener(this);
		actionControls.addActionListener(this);

		update();
	}

	@Override
	public void finish() {
		super.finish();
		drawControls.removeInfrequentDrawListener(this);
		actionControls.removeActionListener(this);
		dismissSnackbar();
	}

	@Override
	public void actionFired(IAction action) {
		switch (action.getActionType()) {
		case ASK_SET_DOCK:
			snackbar = Snackbar
					.make(getView(), R.string.ask_dock, Snackbar.LENGTH_INDEFINITE)
					.setAction(R.string.cancel,view -> taskControls.endTask());
			snackbar.show();
			break;
		case SET_DOCK:
		case ABORT:
			dismissSnackbar();
		}

	}

	@Override
	public void draw() {
		if (hasNewState()) {
			getView().post(this::update);
		}
	}

	private void update() {
		if (!getBuildingState().isConstruction()) {
			ferryOption.setVisibility(View.VISIBLE);
			tradeShipOption.setVisibility(View.VISIBLE);

			DockyardBuilding dockyard = (DockyardBuilding) getBuilding();
			EShipType orderedShip = dockyard.getOrderedShipType();

			if (currentOrderedShip != orderedShip) {
				OriginalImageProvider.get(orderedShip == EShipType.FERRY ? ferrySelectedImageLink : ferryImageLink).setAsImage(ferryImageView);
				OriginalImageProvider.get(orderedShip == EShipType.CARGO_SHIP ? tradeShipSelectedImageLink : tradeShipImageLink).setAsImage(tradeShipImageView);
				currentOrderedShip = orderedShip;
			}
		}
	}

	private void setDockClicked(View view) {
		actionControls.fireAction(new Action(EActionType.ASK_SET_DOCK));
		menuNavigator.dismissMenu();
	}

	private void dismissSnackbar() {
		if (snackbar != null) {
			snackbar.dismiss();
			snackbar = null;
		}
	}
}
