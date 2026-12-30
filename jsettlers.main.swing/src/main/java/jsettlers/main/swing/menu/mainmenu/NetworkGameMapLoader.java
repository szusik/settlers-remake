/*******************************************************************************
 * Copyright (c) 2016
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
package jsettlers.main.swing.menu.mainmenu;

import java.util.Collections;
import java.util.Date;
import java.util.List;

import jsettlers.logic.map.loading.data.IMapData;
import jsettlers.logic.map.loading.MapLoadException;
import jsettlers.common.menu.IJoinableGame;
import jsettlers.common.menu.ILoadableMapPlayer;
import jsettlers.logic.map.loading.EMapStartResources;
import jsettlers.logic.map.loading.MapLoader;
import jsettlers.logic.map.loading.list.IListedMap;
import jsettlers.logic.map.loading.newmap.MapFileHeader;
import jsettlers.graphics.localization.Labels;
import jsettlers.logic.player.PlayerSetting;

/**
 * @author codingberlin
 */
public class NetworkGameMapLoader extends MapLoader {

	private final MapLoader mapLoader;
	private final String gameName;
	private final IJoinableGame joinableGame;

	public NetworkGameMapLoader(IJoinableGame joinableGame) {
		this.joinableGame = joinableGame;
		this.mapLoader = (MapLoader) joinableGame.getMap();
		this.gameName = joinableGame.getName();
	}

	private MapLoader requireMap() throws MapLoadException {
		if (mapLoader == null) throw new MapLoadException(Labels.getString("map-transfer-missing"));
		return mapLoader;
	}

	public IJoinableGame getJoinableGame() {
		return joinableGame;
	}

	@Override
	public MapFileHeader getFileHeader() {
		return mapLoader == null ? null : mapLoader.getFileHeader();
	}

	@Override
	public IListedMap getListedMap() {
		return mapLoader == null ? null : mapLoader.getListedMap();
	}

	@Override
	public IMapData getMapData() throws MapLoadException {
		return requireMap().getMapData();
	}

	@Override
	public MainGridWithUiSettings loadMainGrid(PlayerSetting[] playerSettings) throws MapLoadException {
		return requireMap().loadMainGrid(playerSettings);
	}

	@Override
	public MainGridWithUiSettings loadMainGrid(PlayerSetting[] playerSettings, EMapStartResources startResources)
			throws MapLoadException {
		return requireMap().loadMainGrid(playerSettings, startResources);
	}

	@Override
	public String getMapName() {
		return gameName + " (" + joinableGame.getMapName() + ")";
	}

	@Override
	public String getDescription() {
		return mapLoader == null ? Labels.getString("map-transfer-missing") : mapLoader.getDescription();
	}

	@Override
	public short[] getImage() {
		return mapLoader == null ? null : mapLoader.getImage();
	}

	@Override
	public int getMinPlayers() {
		return mapLoader == null ? 0 : mapLoader.getMinPlayers();
	}

	@Override
	public int getMaxPlayers() {
		return mapLoader == null ? 0 : mapLoader.getMaxPlayers();
	}

	@Override
	public List<ILoadableMapPlayer> getPlayers() {
		return mapLoader == null ? Collections.emptyList() : mapLoader.getPlayers();
	}

	@Override
	public Date getCreationDate() {
		return mapLoader == null ? null : mapLoader.getCreationDate();
	}

	@Override
	public String getMapId() {
		return joinableGame.getMapId();
	}

	@Override
	public int compareTo(MapLoader other) {
		// Network entries can be sorted before a local header exists.
		return getMapName().compareToIgnoreCase(other.getMapName());
	}
}
