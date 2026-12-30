package jsettlers.graphics.map.controls.original.panel.content.notifications;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import go.graphics.EPrimitiveType;
import go.graphics.GLDrawContext;
import go.graphics.UnifiedDrawHandle;
import go.graphics.text.EFontSize;
import go.graphics.text.TextDrawer;
import jsettlers.common.action.Action;
import jsettlers.common.menu.messages.IMessage;
import jsettlers.common.position.ShortPoint2D;
import jsettlers.graphics.action.ActionFireable;
import jsettlers.graphics.action.ExecutableAction;
import jsettlers.graphics.localization.Labels;
import jsettlers.graphics.map.MapDrawContext;
import jsettlers.graphics.map.controls.original.panel.content.AbstractContentProvider;
import jsettlers.graphics.map.controls.original.panel.content.RowListPanel;
import jsettlers.graphics.ui.Label;
import jsettlers.graphics.ui.LabeledButton;
import jsettlers.graphics.ui.UIPanel;

public class WarNotificationsContent extends AbstractContentProvider {
	private final UIPanel panel = new UIPanel();
	private final Consumer<ShortPoint2D> scrollTo;
	private volatile List<IMessage> attacks = Collections.emptyList();
	private boolean showing;
	private boolean unread;

	public WarNotificationsContent(Consumer<ShortPoint2D> scrollTo) {
		this.scrollTo = scrollTo;
		panel.addChild(new Label(Labels.getString("war_notifications_title"), EFontSize.NORMAL), 0, .93f, 1, 1);
		panel.addChild(new AttackList(), .04f, .13f, .96f, .92f);
		panel.addChild(new LabeledButton(Labels.getString("building_notifications_clear"), new ExecutableAction() {
			@Override
			public void execute() {
				clear();
			}
		}), .1f, .02f, .9f, .1f);
	}

	public synchronized void add(IMessage message) {
		List<IMessage> updated = new ArrayList<>(attacks.size() + 1);
		updated.add(message);
		updated.addAll(attacks);
		attacks = updated;
		unread = !showing;
	}

	public synchronized boolean hasUnread() {
		return unread;
	}

	private synchronized void clear() {
		attacks = Collections.emptyList();
		unread = false;
	}

	@Override
	public UIPanel getPanel() {
		return panel;
	}

	@Override
	public synchronized void contentShowing(ActionFireable actionFireable) {
		showing = true;
		unread = false;
	}

	@Override
	public synchronized void contentHiding(ActionFireable actionFireable, AbstractContentProvider nextContent) {
		showing = false;
	}

	private final class AttackList extends RowListPanel<IMessage> {
		private UnifiedDrawHandle flagQuad;

		private AttackList() {
			super(5);
		}

		@Override
		protected List<IMessage> getItems() {
			return attacks;
		}

		@Override
		protected void drawRow(GLDrawContext gl, IMessage message, int index, float left, float bottom, float width, float height) {
			float top = bottom + height;
			ShortPoint2D position = message.getPosition();
			TextDrawer heading = gl.getTextDrawer(EFontSize.NORMAL);
			float inset = 0;
			if (message.getSender() >= 0) {
				float size = heading.getHeight("Ajg");
				drawFlag(gl, message.getSender(), left, top - size * 1.15f, size);
				inset = size * 1.4f;
			}
			float used = drawWrapped(heading, position.x + ", " + position.y, left + inset, top, width - inset, 1, TEXT_COLOR);
			drawWrapped(gl.getTextDrawer(EFontSize.SMALL), Labels.getString(message.getMessageLabel()), left, top - used, width, 3, SECONDARY_TEXT_COLOR);
		}

		private void drawFlag(GLDrawContext gl, byte player, float x, float y, float size) {
			if (flagQuad == null || !flagQuad.isValid()) {
				flagQuad = gl.createUnifiedDrawCall(4, "attack flag", null, null, new float[] {0, 0, 0, 1, 1, 1, 1, 0});
			}
			float pole = Math.max(1, size * .1f);
			flagQuad.drawSimple(EPrimitiveType.Quad, x, y, 0, pole, size, SECONDARY_TEXT_COLOR, 1);
			flagQuad.drawSimple(EPrimitiveType.Quad, x + pole, y + size * .4f, 0, size * .9f, size * .6f, MapDrawContext.getPlayerColor(player), 1);
		}

		@Override
		protected Action getRowAction(IMessage message) {
			return new ExecutableAction() {
				@Override
				public void execute() {
					scrollTo.accept(message.getPosition());
				}
			};
		}

		@Override
		protected String getEmptyText() {
			return Labels.getString("war_notifications_empty");
		}
	}
}
