/*******************************************************************************
 * Copyright (c) 2015, 2016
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
 *******************************************************************************/
package jsettlers.common.menu;

import java.util.Collections;
import java.util.Set;
import java.util.function.Consumer;

import jsettlers.common.ai.EPlayerType;
import jsettlers.common.map.IGraphicsGrid;
import jsettlers.common.player.IEndgameStatistic;
import jsettlers.common.player.IInGamePlayer;
import jsettlers.common.statistics.IGameTimeProvider;

/**
 * This interface represents a started game offering the methods the UI needs.
 * 
 * @author michael
 * @author Andreas Eberle
 */
public interface IStartedGame {
	/**
	 * Gets the grid that should be displayed to the user.
	 *
	 * @return
	 */
	IGraphicsGrid getMap();

	/**
	 * Gets an {@link IGameTimeProvider} implementation used to supply the UI with game time information.
	 *
	 * @return
	 */
	IGameTimeProvider getGameTimeProvider();

	/**
	 *
	 * @return null or all {@link IInGamePlayer}s
	 */
	IInGamePlayer[] getAllInGamePlayers();

	IInGamePlayer getInGamePlayer();

	void setGameExitListener(Consumer<IStartedGame> exitListener);

	boolean isShutdownFinished();

	boolean isMultiplayerGame();

	default Set<Integer> getLivingMovableIds() {
		return Collections.emptySet();
	}

	/**
	 * Registers a listener that is called when the connection to the server of a network match is lost. The game is paused at that point and
	 * waits until either {@link #continueWithoutServer(EPlayerType)} is called or the game is exited. The listener may be called from any thread and
	 * is called immediately if the connection is already lost.
	 */
	default void setConnectionLostListener(Runnable listener) {
	}

	/**
	 * Continues a network match whose server connection was lost as a local game. All other human players are taken over by computer players.
	 *
	 * @param aiType
	 *            The type of the computer players replacing the other human players.
	 */
	default void continueWithoutServer(EPlayerType aiType) {
	}
}