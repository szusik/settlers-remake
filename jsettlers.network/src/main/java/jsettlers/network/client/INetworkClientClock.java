/*******************************************************************************
 * Copyright (c) 2015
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
package jsettlers.network.client;

import jsettlers.network.client.interfaces.IGameClock;
import jsettlers.network.client.task.ISyncTasksPacketScheduler;
import jsettlers.network.client.task.packets.TaskPacket;
import jsettlers.network.client.time.ISynchronizableClock;

/**
 * This interface combines the three interfaces {@link IGameClock}, {@link ISynchronizableClock}, {@link ISyncTasksPacketScheduler}.
 * 
 * @author Andreas Eberle
 * 
 */
public interface INetworkClientClock extends IGameClock, ISynchronizableClock, ISyncTasksPacketScheduler {

	/**
	 * @return The game time in milliseconds the clock may still advance before it has to wait for the next lockstep.
	 */
	int getLockstepLeadInMs();

	/**
	 * @return True if the clock is currently waiting for the next lockstep.
	 */
	boolean isWaitingForLockstep();

	/**
	 * @return The number of times the clock had to wait for a lockstep.
	 */
	int getLockstepWaitCount();

	/**
	 * @return The total time in milliseconds the clock had to wait for locksteps.
	 */
	long getLockstepWaitTimeInMs();

	/**
	 * Lets the clock run without a server: it no longer waits for locksteps. Wakes up the clock if it is currently waiting for one.
	 */
	void switchToOfflineMode();

	/**
	 * Schedules the given task directly in this clock, without sending it to a server. Only valid after {@link #switchToOfflineMode()}.
	 */
	void scheduleLocalTask(TaskPacket task);
}
