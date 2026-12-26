package jsettlers.main.android.core.resources;

import android.annotation.TargetApi;
import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.preference.PreferenceManager;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import jsettlers.logic.map.loading.MapLoader;
import jsettlers.logic.map.loading.list.IListedMap;
import jsettlers.logic.map.loading.list.IMapLister;
import jsettlers.logic.map.loading.newmap.MapFileHeader;

@TargetApi(21)
public final class AndroidDocumentMapLister implements IMapLister {
	public static final String FOLDER_KEY = "additional-maps-tree";
	private final ContentResolver resolver;
	private final Uri tree;

	AndroidDocumentMapLister(Context context, Uri tree) {
		this.resolver = context.getContentResolver();
		this.tree = tree;
	}

	public static Uri getFolder(Context context) {
		String value = PreferenceManager.getDefaultSharedPreferences(context).getString(FOLDER_KEY, null);
		return value == null ? null : Uri.parse(value);
	}

	@Override
	public void listMaps(IMapListerCallable callback) {
		Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
		String[] columns = { Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE };
		try (Cursor cursor = resolver.query(children, columns, null, null, null)) {
			while (cursor != null && cursor.moveToNext()) {
				String name = cursor.getString(1);
				if (!Document.MIME_TYPE_DIR.equals(cursor.getString(2)) && MapLoader.isExtensionKnown(name)) {
					Uri file = DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0));
					callback.foundMap(new DocumentMap(file, name));
				}
			}
		} catch (SecurityException | IllegalArgumentException e) {
			Log.w("AdditionalMaps", "Cannot access selected folder", e);
		}
	}

	@Override
	public OutputStream getOutputStream(MapFileHeader header) {
		throw new UnsupportedOperationException();
	}

	private final class DocumentMap implements IListedMap {
		private final Uri file;
		private final String name;

		DocumentMap(Uri file, String name) {
			this.file = file;
			this.name = name;
		}

		@Override
		public String getFileName() {
			return name;
		}

		@Override
		public InputStream getInputStream() throws IOException {
			try {
				InputStream stream = resolver.openInputStream(file);
				if (stream == null) {
					throw new IOException("Cannot open " + name);
				}
				return stream;
			} catch (SecurityException e) {
				throw new IOException(e);
			}
		}

		@Override
		public boolean isCompressed() {
			return MapLoader.checkExtension(name, MapLoader.MAP_EXTENSION_COMPRESSED);
		}

		@Override
		public File getFile() {
			throw new UnsupportedOperationException();
		}

		@Override
		public void delete() {
			throw new UnsupportedOperationException();
		}
	}
}
