package jsettlers.main.android.gameplay.controlsmenu.buildqueue;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import android.os.Bundle;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.support.v7.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import jsettlers.common.action.SelectBuildingAction;
import jsettlers.graphics.localization.Labels;
import jsettlers.graphics.map.MapContent;
import jsettlers.graphics.messages.BuildingNotifications;
import jsettlers.graphics.messages.BuildingNotifications.Entry;
import jsettlers.main.android.R;
import jsettlers.main.android.core.controls.ControlsResolver;
import jsettlers.main.android.core.events.DrawEvents;
import jsettlers.main.android.gameplay.navigation.MenuNavigator;
import jsettlers.main.android.gameplay.navigation.MenuNavigatorProvider;

public class BuildingAlertsFragment extends Fragment {
	@Override
	public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
		return inflater.inflate(R.layout.menu_building_alerts, container, false);
	}

	@Override
	public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
		super.onViewCreated(view, savedInstanceState);
		ControlsResolver controls = new ControlsResolver(requireActivity());
		MenuNavigator navigator = ((MenuNavigatorProvider) requireActivity()).getMenuNavigator();
		MapContent map = controls.getMapContent();
		BuildingNotifications notifications = map.getBuildingNotifications();

		((TextView) view.findViewById(R.id.building_alerts_title)).setText(Labels.getString("building_notifications_title"));
		TextView empty = view.findViewById(R.id.building_alerts_empty);
		empty.setText(Labels.getString("building_notifications_empty"));
		Button clear = view.findViewById(R.id.building_alerts_clear);
		clear.setText(Labels.getString("building_notifications_clear"));

		AlertAdapter adapter = new AlertAdapter(entry -> {
			navigator.dismissMenu();
			map.fireAction(new SelectBuildingAction(entry.getBuilding()));
		});
		RecyclerView list = view.findViewById(R.id.building_alerts_list);
		list.setAdapter(adapter);

		Runnable refresh = () -> {
			List<Entry> entries = notifications.currentEntries();
			adapter.setEntries(entries);
			empty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
			clear.setEnabled(!entries.isEmpty());
		};
		clear.setOnClickListener(button -> {
			notifications.clear();
			refresh.run();
		});
		refresh.run();
		new DrawEvents(controls.getDrawControls()).observe(getViewLifecycleOwner(), ignored -> refresh.run());
	}

	private static final class AlertAdapter extends RecyclerView.Adapter<AlertHolder> {
		private final Consumer<Entry> showBuilding;
		private List<Entry> entries = Collections.emptyList();

		private AlertAdapter(Consumer<Entry> showBuilding) {
			this.showBuilding = showBuilding;
		}

		void setEntries(List<Entry> updatedEntries) {
			if (!entries.equals(updatedEntries)) {
				entries = updatedEntries;
				notifyDataSetChanged();
			}
		}

		@Override
		public AlertHolder onCreateViewHolder(ViewGroup parent, int viewType) {
			View row = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
			return new AlertHolder(row);
		}

		@Override
		public void onBindViewHolder(AlertHolder holder, int position) {
			Entry entry = entries.get(position);
			holder.name.setText(Labels.getName(entry.getBuilding().getBuildingVariant().getType()));
			holder.message.setText(Labels.getString(entry.getLabel()));
			holder.itemView.setOnClickListener(view -> showBuilding.accept(entry));
		}

		@Override
		public int getItemCount() {
			return entries.size();
		}
	}

	private static final class AlertHolder extends RecyclerView.ViewHolder {
		private final TextView name;
		private final TextView message;

		private AlertHolder(View row) {
			super(row);
			name = row.findViewById(android.R.id.text1);
			message = row.findViewById(android.R.id.text2);
		}
	}
}
