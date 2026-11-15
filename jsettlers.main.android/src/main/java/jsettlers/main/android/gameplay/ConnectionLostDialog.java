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

package jsettlers.main.android.gameplay;

import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.v4.app.DialogFragment;
import android.support.v7.app.AlertDialog;
import android.util.TypedValue;
import android.widget.TextView;

import jsettlers.common.ai.EPlayerType;
import jsettlers.graphics.localization.Labels;
import jsettlers.main.android.R;
import jsettlers.main.android.core.controls.ControlsResolver;
import jsettlers.main.android.core.controls.GameMenu;
import jsettlers.main.android.mainmenu.MainActivity_;

/**
 * Shown when the connection to the server of a network match is lost. The game stays paused until the user either quits or continues without the
 * server, choosing the difficulty of the computer players that take over the other human players.
 */
public class ConnectionLostDialog extends DialogFragment {
	private static final EPlayerType[] AI_TYPES = EPlayerType.VALUES_AI_ONLY;
	private static final String SAVE_SELECTED_AI = "selected_ai";

	private int selectedAi = indexOf(EPlayerType.AI_HARD);

	public static ConnectionLostDialog create() {
		return new ConnectionLostDialog();
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setCancelable(false);
		if (savedInstanceState != null) {
			selectedAi = savedInstanceState.getInt(SAVE_SELECTED_AI, selectedAi);
		}
	}

	@NonNull
	@Override
	public Dialog onCreateDialog(Bundle savedInstanceState) {
		String[] aiNames = new String[AI_TYPES.length];
		for (int i = 0; i < AI_TYPES.length; i++) {
			aiNames[i] = Labels.getString("player-type-" + AI_TYPES[i].name());
		}

		// an AlertDialog can't show a message together with a choice list and its title is single line, so title and message go in a custom title
		TextView titleView = new TextView(requireActivity());
		int padding = (int) (20 * getResources().getDisplayMetrics().density);
		titleView.setPadding(padding, padding, padding, padding / 2);
		titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
		titleView.setText(getString(R.string.connection_lost_title) + "\n\n" + getString(R.string.connection_lost_message));

		AlertDialog dialog = new AlertDialog.Builder(requireActivity())
				.setCustomTitle(titleView)
				.setSingleChoiceItems(aiNames, selectedAi, (d, which) -> selectedAi = which)
				.setPositiveButton(R.string.connection_lost_continue, (d, which) -> getGameMenu().continueWithoutServer(AI_TYPES[selectedAi]))
				.setNegativeButton(R.string.connection_lost_quit, (d, which) -> quit())
				.create();
		dialog.setCanceledOnTouchOutside(false);
		return dialog;
	}

	@Override
	public void onSaveInstanceState(@NonNull Bundle outState) {
		super.onSaveInstanceState(outState);
		outState.putInt(SAVE_SELECTED_AI, selectedAi);
	}

	private void quit() {
		getGameMenu().quitConfirm();
		MainActivity_.intent(requireActivity()).start();
	}

	private GameMenu getGameMenu() {
		return new ControlsResolver(requireActivity()).getGameMenu();
	}

	private static int indexOf(EPlayerType type) {
		for (int i = 0; i < AI_TYPES.length; i++) {
			if (AI_TYPES[i] == type) {
				return i;
			}
		}
		return 0;
	}
}
