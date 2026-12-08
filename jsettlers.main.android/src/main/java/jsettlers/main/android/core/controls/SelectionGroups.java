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
package jsettlers.main.android.core.controls;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import android.arch.lifecycle.LiveData;
import android.arch.lifecycle.MutableLiveData;

import jsettlers.common.action.SelectMovablesAction;
import jsettlers.common.menu.ISelectionGroupStore;
import jsettlers.common.menu.SelectionGroupState;
import jsettlers.common.selectable.ISelectionSet;
import jsettlers.logic.movable.MovableManager;
import jsettlers.logic.movable.interfaces.ILogicMovable;

public class SelectionGroups implements SelectionListener, DrawListener, ISelectionGroupStore {
	private final ActionControls actionControls;
	private final SelectionGroupState groups = new SelectionGroupState(Integer.MAX_VALUE);
	private final MutableLiveData<List<Integer>> groupNumbers = new MutableLiveData<>();
	private final MutableLiveData<Integer> nextGroupNumber = new MutableLiveData<>();
	private final MutableLiveData<Boolean> canSaveSelection = new MutableLiveData<>();
	private final MutableLiveData<Integer> activeGroupNumber = new MutableLiveData<>();

	SelectionGroups(ActionControls actionControls) {
		this.actionControls = actionControls;
		groupsChanged();
	}

	public LiveData<List<Integer>> getGroupNumbers() {
		return groupNumbers;
	}

	public LiveData<Integer> getNextGroupNumber() {
		return nextGroupNumber;
	}

	public LiveData<Boolean> getCanSaveSelection() {
		return canSaveSelection;
	}

	public LiveData<Integer> getActiveGroupNumber() {
		return activeGroupNumber;
	}

	public synchronized void removeActiveGroup() {
		groups.removeActiveGroup();
		groupsChanged();
	}

	public synchronized void saveSelection() {
		groups.saveSelection();
		groupsChanged();
	}

	public synchronized void select(int groupNumber) {
		SelectMovablesAction action = groups.select(groupNumber);
		if (action != null) {
			actionControls.fireAction(action);
		}
	}

	@Override
	public Map<Integer, Set<Integer>> getSelectionGroups() {
		return groups.getSelectionGroups();
	}

	@Override
	public synchronized void restoreSelectionGroups(Map<Integer, Set<Integer>> savedGroups) {
		groups.restoreSelectionGroups(savedGroups);
		groupsChanged();
	}

	@Override
	public synchronized void selectionChanged(ISelectionSet selection) {
		groups.selectionChanged(selection);
		canSaveSelection.postValue(groups.canSaveSelection());
		activeGroupNumber.postValue(groups.getActiveGroup());
	}

	@Override
	public synchronized void draw() {
		if (groups.getGroupNumbers().isEmpty()) {
			return;
		}

		Set<Integer> aliveIds = new HashSet<>();
		for (ILogicMovable movable : MovableManager.getAllMovables()) {
			aliveIds.add(movable.getID());
		}
		if (groups.retainLivingMembers(aliveIds)) {
			groupsChanged();
		}
	}

	private void groupsChanged() {
		groupNumbers.postValue(groups.getGroupNumbers());
		nextGroupNumber.postValue(groups.getNextGroupNumber());
		canSaveSelection.postValue(groups.canSaveSelection());
		activeGroupNumber.postValue(groups.getActiveGroup());
	}
}
