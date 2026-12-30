package jsettlers.main.swing.menu.multiplayer;

import java.awt.Component;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.ExecutionException;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;

import jsettlers.common.menu.IJoinableGame;
import jsettlers.common.menu.IMultiplayerConnector;
import jsettlers.common.menu.IMultiplayerConnector.MapDownloadResult;
import jsettlers.graphics.localization.Labels;

final class MapDownloadDialog {
	private MapDownloadDialog() {
	}

	static void confirm(Component parent, IMultiplayerConnector server, IJoinableGame game, Runnable join) {
		String title = Labels.getString("map-transfer-title");
		if (!game.supportsMapTransfers()) {
			showError(parent, MapDownloadResult.OUTDATED);
			return;
		}
		String cancel = Labels.getString("multiplayer-server-cancel");
		Object[] options = { Labels.getString("map-transfer-download"), cancel };
		int choice = JOptionPane.showOptionDialog(parent, Labels.getString("map-transfer-confirm", game.getMapName()),
				title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, cancel);
		if (choice != 0) return;

		JProgressBar progress = new JProgressBar(0, 100);
		progress.setStringPainted(true);
		JOptionPane pane = new JOptionPane(new Object[] { Labels.getString("map-transfer-progress"), progress },
				JOptionPane.INFORMATION_MESSAGE, JOptionPane.DEFAULT_OPTION, null, new Object[] { cancel });
		JDialog dialog = pane.createDialog(parent, title);
		SwingWorker<MapDownloadResult, Void> worker = new SwingWorker<MapDownloadResult, Void>() {
			@Override
			protected MapDownloadResult doInBackground() {
				return server.downloadMap(game, this::setProgress);
			}

			@Override
			protected void done() {
				dialog.dispose();
				if (isCancelled()) return;
				try {
					MapDownloadResult result = get();
					if (result == MapDownloadResult.SUCCESS) join.run();
					else showError(parent, result);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				} catch (ExecutionException e) {
					showError(parent, MapDownloadResult.FAILED);
				}
			}
		};
		worker.addPropertyChangeListener(event -> {
			if ("progress".equals(event.getPropertyName())) progress.setValue(worker.getProgress());
		});
		dialog.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent event) {
				worker.cancel(true);
			}
		});
		worker.execute();
		dialog.setVisible(true);
		if (!worker.isDone()) worker.cancel(true);
		dialog.dispose();
	}

	private static void showError(Component parent, MapDownloadResult result) {
		JOptionPane.showMessageDialog(parent, Labels.getString("map-transfer-" + result.name()),
				Labels.getString("map-transfer-title"), JOptionPane.WARNING_MESSAGE);
	}
}
