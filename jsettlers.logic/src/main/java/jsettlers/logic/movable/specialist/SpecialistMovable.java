package jsettlers.logic.movable.specialist;

import jsettlers.common.movable.EMovableType;
import jsettlers.common.position.ShortPoint2D;
import jsettlers.logic.movable.Movable;
import jsettlers.logic.movable.interfaces.AbstractMovableGrid;
import jsettlers.logic.movable.other.AttackableHumanMovable;
import jsettlers.logic.player.Player;

public abstract class SpecialistMovable extends AttackableHumanMovable {
	private static final long serialVersionUID = 1L;

	protected SpecialistMovable(AbstractMovableGrid grid, EMovableType type, ShortPoint2D position, Player player, Movable replace) {
		super(grid, type, position, player, replace);
	}

	public boolean convertToBearer() {
		if (!player.equals(grid.getPlayerAt(position))) {
			return false;
		}

		createMovable(EMovableType.BEARER, player, position, grid, this);
		return true;
	}
}
