package jsettlers.main.swing;

import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import jsettlers.common.ai.EPlayerType;
import jsettlers.common.menu.IStartedGame;
import jsettlers.graphics.localization.Labels;
import jsettlers.network.client.NetworkClient;

/** One instance per desktop match. Only the Swing event thread changes dialog state. */
final class ConnectionLostDialog {
	private final JFrame owner;
	private final IStartedGame game;
	private final NetworkClient client;
	private final Runnable quit;
	private JDialog dialog;
	private boolean listening;
	private boolean lastPlayerLeft;
	private EPlayerType pendingAi;

	ConnectionLostDialog(JFrame owner, IStartedGame game, NetworkClient client, Runnable quit) {
		this.owner = owner;
		this.game = game;
		this.client = client;
		this.quit = quit;
	}

	void startListening() {
		listening = true;
		game.setConnectionLostListener(() -> SwingUtilities.invokeLater(this::connectionLost));
		client.setPlayerLeftListener(() -> SwingUtilities.invokeLater(this::playerLeft));
	}

	void stopListening() {
		listening = false;
		client.setPlayerLeftListener(null);
		game.setConnectionLostListener(null);
		closeDialog();
	}

	private void playerLeft() {
		if (!listening || !client.isConnected() || pendingAi != null) return;
		if (client.getOtherPlayerNames().isEmpty()) {
			lastPlayerLeft = true;
			closeDialog();
			client.disconnectForOfflinePlay();
		} else if (dialog == null) {
			// Other humans are still playing. Do not disconnect them by default.
			showChoices(true);
		}
	}

	private void connectionLost() {
		if (!listening) return;
		closeDialog();
		if (pendingAi != null) {
			continueOffline(pendingAi);
		} else {
			showChoices(false);
		}
	}

	private void closeDialog() {
		if (dialog != null) {
			dialog.dispose();
			dialog = null;
		}
	}

	private void continueOffline(EPlayerType ai) {
		stopListening();
		game.continueWithoutServer(ai);
	}

	private void showChoices(boolean online) {
		EPlayerType[] types = EPlayerType.VALUES_AI_ONLY;
		JComboBox<String> difficulty = new JComboBox<>();
		for (EPlayerType type : types) {
			difficulty.addItem(Labels.getString("player-type-" + type.name()));
			if (type == EPlayerType.AI_HARD) difficulty.setSelectedIndex(difficulty.getItemCount() - 1);
		}

		String title = Labels.getString(online || lastPlayerLeft ? "player-departed-title" : "connection-lost-title");
		String message = Labels.getString(online ? "player-departed-online" : "connection-lost-paused");
		String proceed = Labels.getString("connection-lost-continue");
		String exit = Labels.getString("game-menu-quit");
		String stay = Labels.getString("player-departed-stay");
		Object[] options = online ? new Object[] { stay, proceed, exit } : new Object[] { proceed, exit };
		JOptionPane pane = new JOptionPane(new Object[] { message, Labels.getString("connection-lost-ai"), difficulty },
				JOptionPane.QUESTION_MESSAGE, JOptionPane.DEFAULT_OPTION, null, options, options[0]);
		JDialog current = pane.createDialog(owner, title);
		dialog = current;
		if (!online) current.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
		do {
			current.setVisible(true);
			// A second departure or a lost connection can supersede an open dialog.
			if (dialog != current) return;
		} while (!online && !proceed.equals(pane.getValue()) && !exit.equals(pane.getValue()));
		closeDialog();

		if (exit.equals(pane.getValue())) {
			stopListening();
			quit.run();
		} else if (proceed.equals(pane.getValue())) {
			EPlayerType ai = types[difficulty.getSelectedIndex()];
			if (online) {
				// Wait for the game to pause and switch clocks before handing players to AI.
				pendingAi = ai;
				client.disconnectForOfflinePlay();
			} else {
				continueOffline(ai);
			}
		}
	}
}
