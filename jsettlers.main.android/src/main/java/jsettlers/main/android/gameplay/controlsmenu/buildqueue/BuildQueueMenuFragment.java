/*
 * Copyright (c) 2026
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
package jsettlers.main.android.gameplay.controlsmenu.buildqueue;

import org.androidannotations.annotations.AfterViews;
import org.androidannotations.annotations.EFragment;
import org.androidannotations.annotations.ViewById;

import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.app.FragmentPagerAdapter;
import android.support.v4.view.ViewPager;
import android.view.View;

import biz.laenger.android.vpbs.BottomSheetUtils;
import jsettlers.main.android.R;

@EFragment(R.layout.menu_view_pager)
public class BuildQueueMenuFragment extends Fragment {
	private static final String SHOW_ALERTS = "show_alerts";
	private static final String SHOW_WAR_ALERTS = "show_war_alerts";

	public static BuildQueueMenuFragment newInstance() {
		return new BuildQueueMenuFragment_();
	}

	public static BuildQueueMenuFragment newAlertsInstance() {
		return newAlertsInstance(SHOW_ALERTS);
	}

	public static BuildQueueMenuFragment newWarAlertsInstance() {
		return newAlertsInstance(SHOW_WAR_ALERTS);
	}

	private static BuildQueueMenuFragment newAlertsInstance(String key) {
		BuildQueueMenuFragment fragment = newInstance();
		Bundle arguments = new Bundle();
		arguments.putBoolean(key, true);
		fragment.setArguments(arguments);
		return fragment;
	}

	@ViewById(R.id.view_pager)
	ViewPager viewPager;

	@AfterViews
	void setupBottomSheet() {
		Bundle arguments = getArguments();
		boolean showAlerts = arguments != null && arguments.getBoolean(SHOW_ALERTS);
		boolean showWarAlerts = arguments != null && arguments.getBoolean(SHOW_WAR_ALERTS);
		if (showAlerts || showWarAlerts) {
			getView().findViewById(R.id.circle_indicator).setVisibility(View.GONE);
		}
		BottomSheetUtils.setupViewPager(viewPager); // lets the list scroll inside of the bottom sheet
		viewPager.setAdapter(new FragmentPagerAdapter(getChildFragmentManager()) {
			@Override
			public int getCount() {
				return 1;
			}

			@Override
			public Fragment getItem(int position) {
				if (showWarAlerts) {
					return new WarAlertsFragment();
				}
				return showAlerts ? new BuildingAlertsFragment() : BuildQueueFragment.newInstance();
			}
		});
	}
}
