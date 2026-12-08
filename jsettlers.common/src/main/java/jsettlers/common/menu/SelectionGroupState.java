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
package jsettlers.common.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import jsettlers.common.action.SelectMovablesAction;
import jsettlers.common.movable.IIDable;
import jsettlers.common.selectable.ESelectionType;
import jsettlers.common.selectable.ISelectable;
import jsettlers.common.selectable.ISelectionSet;

/** Local selection groups keyed by movable ID so membership survives job changes. */
public final class SelectionGroupState implements ISelectionGroupStore {
	private final int maximumGroupNumber;
	private final TreeMap<Integer, Set<Integer>> groups = new TreeMap<>();

	private Integer requestedGroup;
	private Integer activeGroup;
	private ISelectionSet selection;

	public SelectionGroupState(int maximumGroupNumber) {
		this.maximumGroupNumber = maximumGroupNumber;
	}

	public synchronized List<Integer> getGroupNumbers() {
		return new ArrayList<>(groups.keySet());
	}

	public synchronized Integer getActiveGroup() {
		return activeGroup;
	}

	/** Returns zero when every slot is occupied. */
	public synchronized int getNextGroupNumber() {
		int number = 1;
		while (groups.containsKey(number)) {
			number++;
		}
		return number <= maximumGroupNumber ? number : 0;
	}

	public synchronized boolean canSaveSelection() {
		return selection != null && selection.getSize() > 0
				&& selection.getSelectionType() != ESelectionType.BUILDING && getNextGroupNumber() != 0;
	}

	public synchronized void saveSelection() {
		if (!canSaveSelection()) {
			return;
		}

		Set<Integer> members = new HashSet<>();
		for (ISelectable selectable : selection) {
			if (selectable instanceof IIDable) {
				members.add(((IIDable) selectable).getID());
			}
		}

		if (!members.isEmpty()) {
			groups.put(getNextGroupNumber(), members);
		}
	}

	public synchronized void removeActiveGroup() {
		if (activeGroup != null) {
			groups.remove(activeGroup);
			activeGroup = null;
		}
	}

	public synchronized SelectMovablesAction select(int groupNumber) {
		Set<Integer> members = groups.get(groupNumber);
		if (members == null) {
			return null;
		}
		requestedGroup = groupNumber;
		return new SelectMovablesAction(new HashSet<>(members));
	}

	public synchronized void selectionChanged(ISelectionSet selection) {
		this.selection = selection;
		if (requestedGroup != null) {
			activeGroup = isPartOfGroup(selection, groups.get(requestedGroup)) ? requestedGroup : null;
			requestedGroup = null;
		} else if (activeGroup != null && !isPartOfGroup(selection, groups.get(activeGroup))) {
			activeGroup = null;
		}
	}

	private static boolean isPartOfGroup(ISelectionSet selection, Set<Integer> members) {
		if (selection == null || selection.getSize() == 0 || members == null) {
			return false;
		}
		for (ISelectable selectable : selection) {
			if (!(selectable instanceof IIDable) || !members.contains(((IIDable) selectable).getID())) {
				return false;
			}
		}
		return true;
	}

	public synchronized boolean retainLivingMembers(Set<Integer> aliveIds) {
		boolean removedGroup = groups.values().removeIf(members -> {
			members.retainAll(aliveIds);
			return members.isEmpty();
		});
		if (activeGroup != null && !groups.containsKey(activeGroup)) {
			activeGroup = null;
		}
		return removedGroup;
	}

	@Override
	public synchronized Map<Integer, Set<Integer>> getSelectionGroups() {
		Map<Integer, Set<Integer>> copy = new HashMap<>();
		groups.forEach((number, members) -> copy.put(number, new HashSet<>(members)));
		return copy;
	}

	@Override
	public synchronized void restoreSelectionGroups(Map<Integer, Set<Integer>> savedGroups) {
		groups.clear();
		activeGroup = null;
		requestedGroup = null;
		savedGroups.forEach((number, members) -> {
			if (number >= 1 && number <= maximumGroupNumber && !members.isEmpty()) {
				groups.put(number, new HashSet<>(members));
			}
		});
	}
}
