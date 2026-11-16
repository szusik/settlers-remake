package jsettlers.main.android.mainmenu.home;

import android.arch.lifecycle.ViewModelProviders;
import android.support.v4.app.Fragment;
import android.support.v7.widget.RecyclerView;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.stream.Collectors;

import android.content.Context;

import jsettlers.main.android.R;
import jsettlers.main.android.core.AndroidPreferences;
import jsettlers.main.android.databinding.VhMultiPlayerBinding;
import jsettlers.main.android.mainmenu.navigation.MainMenuNavigator;

public class MultiPlayerViewHolder extends RecyclerView.ViewHolder {

	private final MainMenuNavigator mainMenuNavigator;

	public MultiPlayerViewHolder(View itemView, Fragment parent, MainMenuNavigator mainMenuNavigator) {
		super(itemView);
		this.mainMenuNavigator = mainMenuNavigator;

		MainMenuViewModel viewModel = ViewModelProviders.of(parent).get(MainMenuViewModel.class);
		VhMultiPlayerBinding binding = VhMultiPlayerBinding.bind(itemView);
		binding.setLifecycleOwner(parent);
		binding.setViewmodel(viewModel);

		TextView connectionStatus = itemView.findViewById(R.id.text_view_connection_status);
		TextView addresses = itemView.findViewById(R.id.text_view_addresses);
		Button connectButton = itemView.findViewById(R.id.button_start_server);

		viewModel.getShowMultiplayerPlayer().observe(parent, z -> mainMenuNavigator.showNewMultiPlayerPicker());
		viewModel.getShowJoinMultiplayerPlayer().observe(parent, z -> mainMenuNavigator.showJoinMultiPlayerPicker());
		viewModel.getShowLoadMultiplayerPlayer().observe(parent, z -> mainMenuNavigator.showLoadMultiPlayerPicker());
		viewModel.getMultiplayerStatus().observe(parent, serverRunning -> {
			boolean running = serverRunning == Boolean.TRUE;
			String ipString = formatLocalIps(itemView.getContext());

			// a running own server is always joined via localhost, see MainApplication.getMultiPlayerConnector()
			String joinAddress = running ? itemView.getContext().getString(R.string.menu_multi_player_address_own_server) : new AndroidPreferences(itemView.getContext()).getServer();
			addresses.setText(itemView.getContext().getString(R.string.menu_multi_player_addresses, ipString, joinAddress));

			if (running) {
				connectionStatus.setText("Server running (possible ips: " + ipString + ")");
				connectButton.setText(R.string.menu_multi_player_stop_server);
			} else {
				connectionStatus.setText("");
				connectButton.setText(R.string.menu_multi_player_start_server);
			}
		});
	}

	/**
	 * @return The site local IPv4 addresses of this device, comma separated, or "unknown".
	 */
	private static String formatLocalIps(Context context) {
		List<InetAddress> ips = new ArrayList<>();
		try {
			Enumeration<NetworkInterface> netIter = NetworkInterface.getNetworkInterfaces();
			while (netIter.hasMoreElements()) {
				NetworkInterface net = netIter.nextElement();
				if (net.isLoopback() || !net.isUp()) {
					continue;
				}

				Enumeration<InetAddress> addresses = net.getInetAddresses();
				while (addresses.hasMoreElements()) {
					InetAddress address = addresses.nextElement();
					if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
						ips.add(address);
						break;
					}
				}
			}
		} catch (SocketException e) {
			e.printStackTrace();
		}

		if (ips.isEmpty()) {
			return context.getString(R.string.menu_multi_player_ip_unknown);
		}
		return ips.stream().map(InetAddress::getHostAddress).collect(Collectors.joining(", "));
	}
}
