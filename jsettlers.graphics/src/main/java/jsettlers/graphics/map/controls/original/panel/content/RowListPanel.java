package jsettlers.graphics.map.controls.original.panel.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import go.graphics.GLDrawContext;
import go.graphics.text.EFontSize;
import go.graphics.text.TextDrawer;
import jsettlers.common.Color;
import jsettlers.common.action.Action;
import jsettlers.common.position.FloatRectangle;
import jsettlers.graphics.action.ExecutableAction;
import jsettlers.graphics.ui.UIPanel;

/**
 * A list of clickable rows that is split into pages when it does not fit.
 * <p>
 * The rows are drawn directly instead of being child elements, because the list changes while the game runs and children must not be changed while another thread looks for the action at a
 * click position.
 *
 * @param <T>
 * 		The type of the listed items.
 */
public abstract class RowListPanel<T> extends UIPanel {
	private static final float PAGER_HEIGHT = .07f;
	protected static final Color TEXT_COLOR = Color.WHITE;
	protected static final Color SECONDARY_TEXT_COLOR = new Color(.75f, .75f, .75f, 1);

	private final int rowsPerPage;
	private volatile int page = 0;
	private volatile int pageCount = 1;
	private volatile List<T> shownRows = Collections.emptyList();

	protected RowListPanel(int rowsPerPage) {
		this.rowsPerPage = rowsPerPage;
	}

	/**
	 * @return The items to list right now. Called for every frame the list is shown.
	 */
	protected abstract List<T> getItems();

	protected abstract void drawRow(GLDrawContext gl, T item, int index, float left, float bottom, float width, float height);

	/**
	 * @return The action to fire when the row of the item is clicked, or null.
	 */
	protected abstract Action getRowAction(T item);

	/**
	 * @return The text shown when there is nothing to list.
	 */
	protected abstract String getEmptyText();

	@Override
	public void drawAt(GLDrawContext gl) {
		super.drawAt(gl);

		List<T> items = getItems();
		int pages = Math.max(1, (items.size() + rowsPerPage - 1) / rowsPerPage);
		int currentPage = Math.min(page, pages - 1);
		pageCount = pages;
		page = currentPage;

		FloatRectangle position = getPosition();
		if (items.isEmpty()) {
			shownRows = Collections.emptyList();
			TextDrawer drawer = gl.getTextDrawer(EFontSize.SMALL);
			drawWrapped(drawer, getEmptyText(), position.getMinX(), position.getMaxY(), position.getWidth(), 4, SECONDARY_TEXT_COLOR);
			return;
		}

		float listBottom = position.getMinY() + (pages > 1 ? PAGER_HEIGHT * position.getHeight() : 0);
		float rowHeight = (position.getMaxY() - listBottom) / rowsPerPage;
		int first = currentPage * rowsPerPage;
		List<T> rows = new ArrayList<>(items.subList(first, Math.min(items.size(), first + rowsPerPage)));
		for (int i = 0; i < rows.size(); i++) {
			float top = position.getMaxY() - i * rowHeight;
			drawRow(gl, rows.get(i), first + i, position.getMinX(), top - rowHeight, position.getWidth(), rowHeight);
		}
		shownRows = rows;

		if (pages > 1) {
			drawPager(gl, position, currentPage, pages);
		}
	}

	private static void drawPager(GLDrawContext gl, FloatRectangle position, int currentPage, int pages) {
		TextDrawer drawer = gl.getTextDrawer(EFontSize.NORMAL);
		float height = PAGER_HEIGHT * position.getHeight();
		String pageText = (currentPage + 1) + "/" + pages;
		float y = position.getMinY() + (height - drawer.getHeight(pageText)) / 2;
		drawer.drawString(position.getMinX() + position.getWidth() * .05f, y, currentPage > 0 ? TEXT_COLOR : SECONDARY_TEXT_COLOR, "<<");
		drawer.drawString(position.getMinX() + (position.getWidth() - drawer.getWidth(pageText)) / 2, y, TEXT_COLOR, pageText);
		drawer.drawString(position.getMaxX() - position.getWidth() * .05f - drawer.getWidth(">>"), y, currentPage < pages - 1 ? TEXT_COLOR : SECONDARY_TEXT_COLOR, ">>");
	}

	@Override
	public Optional<Action> getAction(float relativeX, float relativeY) {
		boolean paged = pageCount > 1;
		if (paged && relativeY < PAGER_HEIGHT) {
			if (relativeX < .35f) {
				return Optional.of(new ChangePage(-1));
			} else if (relativeX > .65f) {
				return Optional.of(new ChangePage(1));
			}
			return Optional.empty();
		}

		float listBottom = paged ? PAGER_HEIGHT : 0;
		int row = (int) ((1 - relativeY) / ((1 - listBottom) / rowsPerPage));
		List<T> rows = shownRows;
		if (row >= 0 && row < rows.size()) {
			return Optional.ofNullable(getRowAction(rows.get(row)));
		}
		return Optional.empty();
	}

	private final class ChangePage extends ExecutableAction {
		private final int delta;

		private ChangePage(int delta) {
			this.delta = delta;
		}

		@Override
		public void execute() {
			page = Math.max(0, Math.min(pageCount - 1, page + delta));
		}
	}

	/**
	 * Draws a text broken into lines that fit the given width, starting at the given top.
	 *
	 * @return The height that was used.
	 */
	protected static float drawWrapped(TextDrawer drawer, String text, float left, float top, float width, int maxLines, Color color) {
		List<String> lines = wrap(drawer, text, width);
		float lineHeight = drawer.getHeight("Ajg") * 1.15f;
		int count = Math.min(maxLines, lines.size());
		for (int i = 0; i < count; i++) {
			String line = lines.get(i);
			if (i == count - 1 && count < lines.size()) {
				line = line + "...";
			}
			drawer.drawString(left, top - (i + 1) * lineHeight, color, line);
		}
		return count * lineHeight;
	}

	private static List<String> wrap(TextDrawer drawer, String text, float width) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			if (line.length() > 0 && drawer.getWidth(line + " " + word) > width) {
				lines.add(line.toString());
				line = new StringBuilder();
			}
			if (line.length() > 0) {
				line.append(' ');
			}
			line.append(word);
		}
		if (line.length() > 0) {
			lines.add(line.toString());
		}
		return lines;
	}
}
