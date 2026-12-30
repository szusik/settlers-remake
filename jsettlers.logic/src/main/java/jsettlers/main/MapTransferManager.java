package jsettlers.main;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import java.util.function.IntConsumer;

import jsettlers.common.menu.IJoinableGame;
import jsettlers.common.menu.IMapDefinition;
import jsettlers.common.menu.IMultiplayerConnector.MapDownloadResult;
import jsettlers.logic.map.loading.MapLoadException;
import jsettlers.logic.map.loading.MapLoader;
import jsettlers.logic.map.loading.list.DirectoryMapLister.ListedMapFile;
import jsettlers.logic.map.loading.list.IListedMap;
import jsettlers.logic.map.loading.list.MapList;
import jsettlers.logic.map.loading.newmap.FreshMapLoader;
import jsettlers.logic.map.loading.newmap.MapFileHeader;
import jsettlers.logic.map.loading.newmap.RemakeMapLoader;
import jsettlers.logic.map.loading.original.OriginalMapLoader;
import jsettlers.network.client.MapTransferService;
import jsettlers.network.common.packets.MapTransferPacket;

/** Shared PC and Android file handling. All I/O runs off the UI and channel threads. */
final class MapTransferManager {
	private MapTransferManager() {
	}

	static void offer(MapTransferService transfers, IMapDefinition selected) {
		transfers.clearOffer();
		if (!(selected instanceof FreshMapLoader || selected instanceof OriginalMapLoader)) return;
		MapLoader loader = (MapLoader) selected;
		IListedMap file = loader.getListedMap();
		boolean original = loader instanceof OriginalMapLoader;
		// Transfer compressed remake maps as bounded plain maps, never as arbitrary archives.
		try (InputStream input = original ? file.getInputStream() : RemakeMapLoader.getMapInputStream(file)) {
			String extension = original ? MapLoader.MAP_EXTENSION_ORIGINAL : MapLoader.MAP_EXTENSION;
			transfers.offer(loader.getMapId(), extension, input);
		} catch (IOException | RuntimeException e) {
			// A local-only match can still be played by participants who have the map.
			System.err.println("Cannot share selected map: " + e.getMessage());
		}
	}

	@FunctionalInterface
	interface Source {
		MapTransferPacket request(String match, int offset) throws InterruptedException, TimeoutException;
	}

	static MapDownloadResult download(Source transfers, IJoinableGame game, MapList maps, IntConsumer progress) {
		if (!game.supportsMapTransfers()) return MapDownloadResult.OUTDATED;
		if (maps.getMapByIdNoDownload(game.getMapId()) != null) return MapDownloadResult.SUCCESS;
		File directory = maps.getMapsDirectory();
		if (directory == null || !directory.isDirectory() || !directory.canWrite()) return MapDownloadResult.FAILED;
		File partial = null;
		try {
			MapTransferPacket info = transfers.request(game.getId(), MapTransferPacket.INFO);
			if (info.getSize() == 0) return MapDownloadResult.UNAVAILABLE;
			if (info.getSize() < 0 || info.getSize() > MapTransferPacket.MAX_SIZE) return MapDownloadResult.INVALID;
			String name = localName(game.getMapName(), info.getExtension());
			if (name == null) return MapDownloadResult.INVALID;
			if (directory.getUsableSpace() < info.getSize()) return MapDownloadResult.NO_SPACE;

			partial = File.createTempFile("map-", ".part", directory);
			MessageDigest digest = MapTransferService.newDigest();
			try (FileOutputStream output = new FileOutputStream(partial)) {
				int written = 0;
				while (written < info.getSize()) {
					if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
					MapTransferPacket chunk = transfers.request(game.getId(), written);
					if (chunk.getSize() == 0) return MapDownloadResult.UNAVAILABLE;
					byte[] bytes = chunk.getData();
					if (chunk.getSize() != info.getSize() || !chunk.getExtension().equals(info.getExtension())
							|| bytes.length != Math.min(MapTransferPacket.CHUNK_SIZE, info.getSize() - written)) {
						return MapDownloadResult.INVALID;
					}
					output.write(bytes);
					digest.update(bytes);
					written += bytes.length;
					progress.accept((int) (99L * written / info.getSize()));
				}
			}
			if (!MessageDigest.isEqual(digest.digest(), info.getData()) || !validMap(partial, name, game)) {
				return MapDownloadResult.INVALID;
			}
			if (Thread.currentThread().isInterrupted()) return MapDownloadResult.FAILED;
			if (!install(maps, partial, name, game.getMapId())) return MapDownloadResult.FAILED;
			progress.accept(100);
			return MapDownloadResult.SUCCESS;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return MapDownloadResult.FAILED;
		} catch (TimeoutException e) {
			return MapDownloadResult.TIMEOUT;
		} catch (IOException | RuntimeException e) {
			return MapDownloadResult.FAILED;
		} finally {
			if (partial != null && partial.exists()) partial.delete();
		}
	}

	static String localName(String name, String extension) {
		if (!MapLoader.MAP_EXTENSION.equals(extension) && !MapLoader.MAP_EXTENSION_ORIGINAL.equals(extension)) return null;
		// Original maps include their basename in the ID. Remake names can contain path separators.
		if (name.isEmpty() || name.length() > 180 || name.startsWith(".") || name.matches("(?s).*[\\\\/:*?\"<>|\\p{Cntrl}].*")) {
			return MapLoader.MAP_EXTENSION.equals(extension) ? "map-" + UUID.randomUUID() + extension : null;
		}
		return name + extension;
	}

	private static boolean validMap(File file, String name, IJoinableGame game) {
		try {
			MapLoader loader = MapLoader.getLoaderForListedMap(new ListedMapFile(file) {
				@Override
				public String getFileName() {
					return name;
				}
			});
			MapFileHeader header = loader.getFileHeader();
			if (header == null || header.getType() != MapFileHeader.MapType.NORMAL || !game.getMapId().equals(loader.getMapId())
					|| !game.getMapName().equals(loader.getMapName()) || header.getWidth() <= 0 || header.getHeight() <= 0
					|| (long) header.getWidth() * header.getHeight() > 2048L * 2048) return false;
			if (loader instanceof FreshMapLoader) {
				// The body repeats dimensions. Check them before the loader allocates terrain arrays.
				try (DataInputStream body = new DataInputStream(((FreshMapLoader) loader).getMapDataStream())) {
					body.readShort();
					if (body.readShort() != header.getWidth() || body.readShort() != header.getHeight()
							|| body.readByte() != header.getMaxPlayers()) return false;
				}
			}
			return loader.getMapData() != null;
		} catch (IOException | MapLoadException | RuntimeException e) {
			return false;
		}
	}

	private static boolean install(MapList maps, File partial, String name, String id) {
		synchronized (maps) {
			if (maps.getMapByIdNoDownload(id) != null) return true;
			File target = new File(maps.getMapsDirectory(), name);
			File conflictFolder = null;
			if (target.exists()) {
				// The map scanner walks subdirectories. Keep both versions under their original names.
				conflictFolder = new File(maps.getMapsDirectory(), "map-" + UUID.randomUUID());
				if (!conflictFolder.mkdir()) return false;
				target = new File(conflictFolder, name);
			}
			if (!partial.renameTo(target)) {
				if (conflictFolder != null) conflictFolder.delete();
				return false;
			}
			maps.foundMap(new ListedMapFile(target));
			if (maps.getMapByIdNoDownload(id) != null) return true;
			target.delete();
			if (conflictFolder != null) conflictFolder.delete();
			return false;
		}
	}
}
