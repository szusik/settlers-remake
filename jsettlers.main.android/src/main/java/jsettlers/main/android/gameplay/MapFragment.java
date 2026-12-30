/*
 * Copyright (c) 2017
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

package jsettlers.main.android.gameplay;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

import org.androidannotations.annotations.AfterViews;
import org.androidannotations.annotations.Click;
import org.androidannotations.annotations.EFragment;
import org.androidannotations.annotations.OptionsItem;
import org.androidannotations.annotations.OptionsMenu;
import org.androidannotations.annotations.ViewById;

import android.arch.lifecycle.Observer;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.support.annotation.Nullable;
import android.support.design.widget.BottomSheetBehavior;
import android.support.v4.app.DialogFragment;
import android.support.v4.app.Fragment;
import android.support.v4.content.ContextCompat;
import android.support.v7.widget.Toolbar;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;

import biz.laenger.android.vpbs.ViewPagerBottomSheetBehavior;
import go.graphics.android.GOSurfaceView;
import go.graphics.area.Area;
import go.graphics.region.Region;
import jsettlers.common.selectable.ESelectionType;
import jsettlers.common.selectable.ISelectionSet;
import jsettlers.graphics.localization.Labels;
import jsettlers.graphics.map.MapContent;
import jsettlers.graphics.map.draw.ImageProvider;
import jsettlers.graphics.messages.BuildingNotifications;
import jsettlers.graphics.messages.WarNotifications;
import jsettlers.logic.constants.MatchConstants;
import jsettlers.main.android.R;
import jsettlers.main.android.core.AndroidPreferences;
import jsettlers.main.android.core.controls.ControlsResolver;
import jsettlers.main.android.core.controls.GameMenu;
import jsettlers.main.android.core.controls.SelectionControls;
import jsettlers.main.android.core.controls.SelectionGroups;
import jsettlers.main.android.core.controls.SelectionListener;
import jsettlers.main.android.core.controls.TaskControls;
import jsettlers.main.android.core.events.DrawEvents;
import jsettlers.main.android.core.navigation.BackPressedListener;
import jsettlers.main.android.core.ui.FragmentUtil;
import jsettlers.main.android.gameplay.controlsmenu.buildings.BuildingsMenuFragment;
import jsettlers.main.android.gameplay.controlsmenu.buildqueue.BuildQueueMenuFragment;
import jsettlers.main.android.gameplay.controlsmenu.goods.GoodsMenuFragment;
import jsettlers.main.android.gameplay.controlsmenu.selection.BuildingSelectionFragment;
import jsettlers.main.android.gameplay.controlsmenu.selection.CarriersSelectionFragment;
import jsettlers.main.android.gameplay.controlsmenu.selection.PriestsSelectionFragment;
import jsettlers.main.android.gameplay.controlsmenu.selection.SelectionFragment;
import jsettlers.main.android.gameplay.controlsmenu.selection.ShipsSelectionFragment;
import jsettlers.main.android.gameplay.controlsmenu.selection.SoldiersSelectionFragment;
import jsettlers.main.android.gameplay.controlsmenu.selection.SpecialistsSelectionFragment;
import jsettlers.main.android.gameplay.controlsmenu.settlers.SettlersMenuFragment;
import jsettlers.main.android.gameplay.customviews.PerformanceOverlayView;
import jsettlers.main.android.gameplay.gamemenu.GameMenuDialog;
import jsettlers.main.android.gameplay.navigation.MenuNavigator;

@EFragment(R.layout.fragment_map)
@OptionsMenu(R.menu.game)
public class MapFragment extends Fragment implements SelectionListener, BackPressedListener, MenuNavigator {
	private static final String TAG_GAME_MENU_DIALOG = "com.jsettlers.gamemenufragment";
	private static final String TAG_CONNECTION_LOST_DIALOG = "com.jsettlers.connectionlostfragment";
	private static final String TAG_FRAGMENT_SELECTION_MENU = "com.jsettlers.selectionmenufragment";
	private static final String TAG_FRAGMENT_BUILDINGS_MENU = "com.jsettlers.buildingsmenufragment";
	private static final String TAG_FRAGMENT_GOODS_MENU = "com.jsettlers.goodsmenufragment";
	private static final String TAG_FRAGMENT_SETTLERS_MENU = "com.jsettlers.settlersmenufragment";
	private static final String TAG_FRAGMENT_BUILD_QUEUE_MENU = "com.jsettlers.buildqueuemenufragment";
	private static final String TAG_FRAGMENT_BUILDING_ALERTS_MENU = "com.jsettlers.buildingalertsmenufragment";
	private static final String TAG_FRAGMENT_WAR_ALERTS_MENU = "com.jsettlers.waralertsmenufragment";
	private static final String SAVE_BOTTOM_SHEET_STATE = "save_bottom_sheet_state";

	private SelectionControls selectionControls;
	private TaskControls taskControls;
	private GameMenu gameMenu;
	private SelectionGroups selectionGroups;
	private ViewPagerBottomSheetBehavior bottomSheetBehavior;
	private SelectionFragment currentSelectionManager = null;

	private final LinkedList<BackPressedListener> backPressedListeners = new LinkedList<>();

	@ViewById(R.id.toolbar)
	Toolbar toolbar;
	@ViewById(R.id.frame_layout)
	FrameLayout frameLayout;
	@ViewById(R.id.bottom_sheet)
	View bottomSheet;
	@ViewById(R.id.button_building_alerts_menu)
	ImageButton buildingAlertsButton;
	@ViewById(R.id.button_war_alerts_menu)
	ImageButton warAlertsButton;
	@ViewById(R.id.performance_overlay)
	PerformanceOverlayView performanceOverlay;
	@ViewById(R.id.layout_selection_groups)
	ViewGroup selectionGroupsLayout;

	@AfterViews
	void setupToolbar() {
		FragmentUtil.setActionBar(this, toolbar);
		FragmentUtil.setDisplayShowTitleEnabled(this, false);
	}

	@AfterViews
	void setupBottomSheet() {
		bottomSheetBehavior = ViewPagerBottomSheetBehavior.from(bottomSheet);
		bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
		bottomSheetBehavior.setHideable(false);
		buildingAlertsButton.setContentDescription(Labels.getString("building_notifications_title"));
	}

	@AfterViews
	void setupControls() {
		ControlsResolver controlsResolver = new ControlsResolver(getActivity());
		selectionControls = controlsResolver.getSelectionControls();
		taskControls = controlsResolver.getTaskControls();
		gameMenu = controlsResolver.getGameMenu();
		addMapViews(controlsResolver.getMapContent());
		warAlertsButton.setContentDescription(Labels.getString("war_notifications_title"));
		BuildingNotifications buildings = controlsResolver.getMapContent().getBuildingNotifications();
		WarNotifications attacks = controlsResolver.getMapContent().getWarNotifications();
		new DrawEvents(controlsResolver.getDrawControls()).observe(getViewLifecycleOwner(), ignored -> {
			if (isMenuOpen()) {
				Fragment menu = getChildFragmentManager().findFragmentById(R.id.container_menu);
				if (menu != null && TAG_FRAGMENT_BUILDING_ALERTS_MENU.equals(menu.getTag())) {
					buildings.markRead();
				} else if (menu != null && TAG_FRAGMENT_WAR_ALERTS_MENU.equals(menu.getTag())) {
					attacks.markRead();
				}
			}
			updateAlertIcon(buildingAlertsButton, buildings.hasUnread());
			updateAlertIcon(warAlertsButton, attacks.hasUnread());
		});
		performanceOverlay.setNetworkStatus(MatchConstants.networkStatus(), MatchConstants.syncChecker());
		selectionGroups = controlsResolver.getSelectionGroups();
	}

	private void updateAlertIcon(ImageButton button, boolean unread) {
		if (button.isActivated() == unread) {
			return;
		}
		button.setActivated(unread);
		if (unread) {
			button.setColorFilter(getResources().getColor(R.color.accent));
		} else {
			button.clearColorFilter();
		}
	}

	@AfterViews
	void registerObservers() {
		gameMenu.isPausedState().observe(this, pauseObserver);
		gameMenu.getGameState().observeForever(gameStateObserver);
		gameMenu.getConnectionLost().observe(this, this::showConnectionLostDialog);
		selectionGroups.getGroupNumbers().observe(this, this::showSelectionGroups);
	}

	private void showConnectionLostDialog(Boolean connectionLost) {
		if (connectionLost != Boolean.TRUE || getChildFragmentManager().isStateSaved()
				|| getChildFragmentManager().findFragmentByTag(TAG_CONNECTION_LOST_DIALOG) != null) {
			return;
		}

		dismissMenu();
		dismissGameMenu();
		ConnectionLostDialog.create().show(getChildFragmentManager(), TAG_CONNECTION_LOST_DIALOG);
	}

	private void showSelectionGroups(List<Integer> groupNumbers) {
		selectionGroupsLayout.removeAllViews();
		LayoutInflater inflater = LayoutInflater.from(getActivity());
		for (int groupNumber : groupNumbers) {
			TextView button = (TextView) inflater.inflate(R.layout.item_selection_group, selectionGroupsLayout, false);
			button.setText(Integer.toString(groupNumber));
			button.setOnClickListener(view -> selectionGroups.select(groupNumber));
			selectionGroupsLayout.addView(button);
		}
	}

	private void addMapViews(MapContent mapContent) {
		Region goRegion = new Region(Region.POSITION_CENTER);
		goRegion.setContent(mapContent);

		Area goArea = new Area();
		goArea.set(goRegion);

		GOSurfaceView goView = new GOSurfaceView(getActivity(), goArea, () -> {
			if(currentSelectionManager != null) return currentSelectionManager.getModifiers();
			return new HashSet<>();
		});
		goView.setContextDestroyedListener(() -> ImageProvider.getInstance().invalidateAll());
		frameLayout.addView(goView);
	}

	@Override
	public void onActivityCreated(@Nullable Bundle savedInstanceState) {
		super.onActivityCreated(savedInstanceState);

		if (savedInstanceState == null) {
			addBuildingsMenuFragment();
		}
	}

	@Override
	public void onResume() {
		super.onResume();
		performanceOverlay.setVisibility(new AndroidPreferences(getActivity()).isStatusOverlayDisplayed() ? View.VISIBLE : View.GONE);
		if (gameMenu.isPausedState().getValue() == Boolean.FALSE) {
			gameMenu.unMute();
		}
		showConnectionLostDialog(gameMenu.getConnectionLost().getValue()); // in case the event arrived while the state was saved
	}

	@Override
	public void onPause() {
		super.onPause();
		gameMenu.mute();
	}

	@Override
	public void onStart() {
		super.onStart();
		selectionControls.addSelectionListener(this);
	}

	@Override
	public void onStop() {
		super.onStop();
		selectionControls.removeSelectionListener(this);
	}

	@Override
	public void onDestroy() {
		super.onDestroy();
		gameMenu.getGameState().removeObserver(gameStateObserver);
	}

	@Override
	public void onSaveInstanceState(Bundle outState) {
		super.onSaveInstanceState(outState);
		outState.putInt(SAVE_BOTTOM_SHEET_STATE, bottomSheetBehavior.getState());
	}

	@Override
	public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
		super.onViewStateRestored(savedInstanceState);
		if (savedInstanceState != null) {
			int bottomSheetState = savedInstanceState.getInt(SAVE_BOTTOM_SHEET_STATE);
			bottomSheetBehavior.setState(bottomSheetState);
		}
	}

	/**
	 * BackPressedListener implementation
	 */
	@Override
	public boolean onBackPressed() {
		for (BackPressedListener backPressedListener : backPressedListeners) {
			boolean handled = backPressedListener.onBackPressed();
			if (handled) {
				return true;
			}
		}

		if (taskControls.isTaskActive()) {
			taskControls.endTask();
			return true;
		}

		if (isMenuOpen()) {
			dismissMenu();
			return true;
		}

		if (selectionControls.getCurrentSelection() != null) {
			selectionControls.deselect();
			return true;
		}

		return true;
	}

	/**
	 * SelectionListener implementation
	 */
	@Override
	public void selectionChanged(ISelectionSet selection) {
		if (selection != null) {
			showSelectionMenu();
		} else {
			if (removeSelectionMenu()) {
				dismissMenu();
			}
		}
	}

	/**
	 * Menu methods
	 */
	@Override
	public boolean isMenuOpen() {
		return bottomSheetBehavior.getState() == ViewPagerBottomSheetBehavior.STATE_EXPANDED;
	}

	@Override
	public void dismissMenu() {
		bottomSheetBehavior.setState(ViewPagerBottomSheetBehavior.STATE_COLLAPSED);
	}

	@Override
	public boolean removeSelectionMenu() {
		Fragment fragment = getChildFragmentManager().findFragmentByTag(TAG_FRAGMENT_SELECTION_MENU);
		if (fragment != null) {
			getChildFragmentManager().beginTransaction().remove(fragment).commit();
			currentSelectionManager = null;
			return true;
		}
		return false;
	}

	@Override
	public void addBackPressedListener(BackPressedListener backPressedListener) {
		backPressedListeners.add(backPressedListener);
	}

	@Override
	public void removeBackPressedListener(BackPressedListener backPressedListener) {
		backPressedListeners.remove(backPressedListener);
	}

	@Click(R.id.button_buildings_menu)
	void showBuildingsMenu() {
		removeSelectionMenu();
		showMenu();
		addBuildingsMenuFragment();
	}

	@Click(R.id.button_goods_menu)
	void showGoodsMenu() {
		removeSelectionMenu();
		showMenu();

		if (getChildFragmentManager().findFragmentByTag(TAG_FRAGMENT_GOODS_MENU) == null) {
			getChildFragmentManager().beginTransaction()
					.replace(R.id.container_menu, GoodsMenuFragment.newInstance(selectionControls.getPlayer().getCivilisation()), TAG_FRAGMENT_GOODS_MENU)
					.commit();
		}
	}

	@Click(R.id.button_settlers_menu)
	void showSettlersMenu() {
		ISelectionSet selection = selectionControls.getCurrentSelection();
		if (currentSelectionManager != null && selection != null && selection.getSelectionType() != ESelectionType.BUILDING) {
			currentSelectionManager.keepSelection(); // the selected settlers can be saved as a group in this menu
		}
		removeSelectionMenu();
		showMenu();

		if (getChildFragmentManager().findFragmentByTag(TAG_FRAGMENT_SETTLERS_MENU) == null) {
			getChildFragmentManager().beginTransaction()
					.replace(R.id.container_menu, SettlersMenuFragment.newInstance(), TAG_FRAGMENT_SETTLERS_MENU)
					.commit();
		}
	}

	@Click(R.id.button_build_queue_menu)
	void showBuildQueueMenu() {
		removeSelectionMenu();
		showMenu();

		if (getChildFragmentManager().findFragmentByTag(TAG_FRAGMENT_BUILD_QUEUE_MENU) == null) {
			getChildFragmentManager().beginTransaction()
					.replace(R.id.container_menu, BuildQueueMenuFragment.newInstance(), TAG_FRAGMENT_BUILD_QUEUE_MENU)
					.commit();
		}
	}

	@Click(R.id.button_building_alerts_menu)
	void showBuildingAlertsMenu() {
		removeSelectionMenu();
		showMenu();

		if (getChildFragmentManager().findFragmentByTag(TAG_FRAGMENT_BUILDING_ALERTS_MENU) == null) {
			getChildFragmentManager().beginTransaction()
					.replace(R.id.container_menu, BuildQueueMenuFragment.newAlertsInstance(), TAG_FRAGMENT_BUILDING_ALERTS_MENU)
					.commit();
		}
	}

	@Click(R.id.button_war_alerts_menu)
	void showWarAlertsMenu() {
		removeSelectionMenu();
		showMenu();

		if (getChildFragmentManager().findFragmentByTag(TAG_FRAGMENT_WAR_ALERTS_MENU) == null) {
			getChildFragmentManager().beginTransaction()
					.replace(R.id.container_menu, BuildQueueMenuFragment.newWarAlertsInstance(), TAG_FRAGMENT_WAR_ALERTS_MENU)
					.commit();
		}
	}

	@OptionsItem(R.id.menu_item_show_game_menu)
	void showGameMenu() {
		dismissMenu();

		if (getChildFragmentManager().findFragmentByTag(TAG_GAME_MENU_DIALOG) == null) {
			GameMenuDialog.create().show(getChildFragmentManager(), TAG_GAME_MENU_DIALOG);
		}
	}

	private void showMenu() {
		bottomSheetBehavior.setState(ViewPagerBottomSheetBehavior.STATE_EXPANDED);
	}

	private void dismissGameMenu() {
		DialogFragment gameMenuDialog = (DialogFragment) getChildFragmentManager().findFragmentByTag(TAG_GAME_MENU_DIALOG);
		if (gameMenuDialog != null) {
			gameMenuDialog.dismiss();
		}
	}

	private void addBuildingsMenuFragment() {
		if (getChildFragmentManager().findFragmentByTag(TAG_FRAGMENT_BUILDINGS_MENU) == null) {
			getChildFragmentManager().beginTransaction()
					.replace(R.id.container_menu, BuildingsMenuFragment.newInstance(selectionControls.getPlayer().getCivilisation()), TAG_FRAGMENT_BUILDINGS_MENU)
					.commit();
		}
	}

	private void showSelectionMenu() {
		switch (selectionControls.getCurrentSelection().getSelectionType()) {
		case BUILDING:
			showMenu();
			currentSelectionManager = BuildingSelectionFragment.newInstance();
			break;
		case SOLDIERS:
			SoldiersSelectionFragment soldiersMenu = SoldiersSelectionFragment.newInstance();
			soldiersMenu.continueFrom(currentSelectionManager, selectionControls.getCurrentSelection());
			currentSelectionManager = soldiersMenu;
			break;
		case PRIESTS:
			showMenu();
			currentSelectionManager = PriestsSelectionFragment.newInstance();
			break;
		case SPECIALISTS:
			currentSelectionManager = SpecialistsSelectionFragment.newInstance();
			break;
		case PEOPLE:
			showMenu();
			currentSelectionManager = CarriersSelectionFragment.newInstance();
			break;
		case SHIPS:
			currentSelectionManager = ShipsSelectionFragment.newInstance();
			break;
		default:
			Log.d("Settlers", "No selection menu for selection type " + selectionControls.getCurrentSelection().getSelectionType().name());
			return;
		}

		getChildFragmentManager().beginTransaction()
				.replace(R.id.container_menu, currentSelectionManager, TAG_FRAGMENT_SELECTION_MENU)
				.commit();
	}

	private Observer<Boolean> pauseObserver = paused -> {
		if (paused) {
			showGameMenu();
			frameLayout.setForeground(new ColorDrawable(ContextCompat.getColor(getActivity(), R.color.paused_mask)));
		} else {
			gameMenu.unMute();
			frameLayout.setForeground(null);
		}
	};

	private Observer<GameMenu.GameState> gameStateObserver = gameState -> {
		if (gameState == GameMenu.GameState.QUITTED) {
			getActivity().finish();
		}
	};
}
