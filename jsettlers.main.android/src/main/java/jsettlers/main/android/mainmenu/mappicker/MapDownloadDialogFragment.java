package jsettlers.main.android.mainmenu.mappicker;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.widget.ProgressBar;
import android.support.annotation.NonNull;
import android.support.v4.app.DialogFragment;
import android.support.v7.app.AlertDialog;

import jsettlers.common.menu.IJoinableGame;
import jsettlers.graphics.localization.Labels;

public class MapDownloadDialogFragment extends DialogFragment {
	static MapDownloadDialogFragment create(IJoinableGame game) {
		Bundle args = new Bundle();
		args.putString("match", game.getId());
		args.putString("map", game.getMapId());
		args.putString("name", game.getMapName());
		MapDownloadDialogFragment dialog = new MapDownloadDialogFragment();
		dialog.setArguments(args);
		return dialog;
	}

	@NonNull
	@Override
	public Dialog onCreateDialog(Bundle savedInstanceState) {
		Bundle args = getArguments();
		if (args == null) {
			JoinMultiPlayerPickerFragment picker = (JoinMultiPlayerPickerFragment) getParentFragment();
			ProgressBar bar = new ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal);
			int padding = Math.round(16 * getResources().getDisplayMetrics().density);
			bar.setPadding(padding, padding, padding, padding);
			picker.viewModel.getDownloadProgress().observe(this, percent -> {
				if (percent != null) bar.setProgress(percent);
			});
			return new AlertDialog.Builder(requireContext())
					.setTitle(Labels.getString("map-transfer-progress"))
					.setView(bar)
					.setNegativeButton(android.R.string.cancel, (dialog, button) -> picker.viewModel.cancelDownload())
					.create();
		}
		return new AlertDialog.Builder(requireContext())
				.setTitle(Labels.getString("map-transfer-title"))
				.setMessage(Labels.getString("map-transfer-confirm", args.getString("name")))
				.setNegativeButton(android.R.string.cancel, null)
				.setPositiveButton(Labels.getString("map-transfer-download"), (dialog, button) -> {
					JoinMultiPlayerPickerFragment picker = (JoinMultiPlayerPickerFragment) getParentFragment();
					picker.viewModel.downloadMap(args.getString("match"), args.getString("map"));
				}).create();
	}

	@Override
	public void onCancel(DialogInterface dialog) {
		super.onCancel(dialog);
		if (getArguments() == null) {
			((JoinMultiPlayerPickerFragment) getParentFragment()).viewModel.cancelDownload();
		}
	}
}
