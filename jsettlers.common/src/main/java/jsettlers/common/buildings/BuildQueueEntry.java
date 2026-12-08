package jsettlers.common.buildings;

/**
 * A building of a player that is still under construction, together with the construction step it is in.
 */
public final class BuildQueueEntry {

	public enum EStage {
		LEVELLING,
		WAITING_FOR_MATERIALS,
		CONSTRUCTING
	}

	private final IBuilding building;
	private final EStage stage;

	public BuildQueueEntry(IBuilding building, EStage stage) {
		this.building = building;
		this.stage = stage;
	}

	public IBuilding getBuilding() {
		return building;
	}

	public EStage getStage() {
		return stage;
	}
}
