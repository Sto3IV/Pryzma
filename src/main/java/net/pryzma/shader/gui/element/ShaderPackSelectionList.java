package net.pryzma.shader.gui.element;

import com.mojang.blaze3d.systems.RenderSystem;
import net.pryzma.shader.PryzmaShaders;
import net.pryzma.shader.gui.GuiUtil;
import net.pryzma.shader.gui.screen.ShaderPackScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import java.net.URI;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.List;

public class ShaderPackSelectionList extends ShaderObjectSelectionList<ShaderPackSelectionList.BaseEntry> {
	private static final Component PACK_LIST_LABEL = Component.translatable("pack.pryzma.list.label").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY);
	private static final Identifier MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/menu_background.png");
	private final ShaderPackScreen screen;
	private final TopButtonRowEntry topButtonRow;
	private final WatchService watcher;
	private final WatchKey key;
	private final PinnedEntry downloadButton;
	private boolean keyValid;
	private ShaderPackEntry applied = null;
	private @Nullable ShaderPackEntry selectedPack = null;

	public ShaderPackSelectionList(ShaderPackScreen screen, Minecraft client, int width, int height, int top, int bottom, int left, int right) {
		super(client, width, bottom, top + 4, bottom, left, right, 20);
		WatchKey key1;
		WatchService watcher1;

		this.screen = screen;
		this.topButtonRow = new TopButtonRowEntry(this, PryzmaShaders.getShaderConfig().areShadersEnabled());
		this.downloadButton = new PinnedEntry(Component.literal("Download Shaders"), () -> this.minecraft.gui.setScreen(new ConfirmLinkScreen(bl -> {
			if (bl) {
				com.mojang.blaze3d.Blaze3D.openUri(URI.create("https://modrinth.com/shaders"));
			}
			this.minecraft.gui.setScreen(this.screen);
		}, URI.create("https://modrinth.com/shaders"), true)));
		try {
			watcher1 = FileSystems.getDefault().newWatchService();
			key1 = PryzmaShaders.getShaderpacksDirectory().register(watcher1,
				StandardWatchEventKinds.ENTRY_CREATE,
				StandardWatchEventKinds.ENTRY_MODIFY,
				StandardWatchEventKinds.ENTRY_DELETE);
			keyValid = true;
		} catch (IOException e) {
			PryzmaShaders.logger.error("Couldn't register file watcher!", e);
			watcher1 = null;
			key1 = null;
			keyValid = false;
		}

		this.key = key1;
		this.watcher = watcher1;
		refresh();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_UP) {
			if (getFocused() == (children().isEmpty() ? null : children().getFirst())) return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public void extractWidgetRenderState(GuiGraphicsExtractor pAbstractSelectionList0, int pInt1, int pInt2, float pFloat3) {
		if (keyValid) {
			for (WatchEvent<?> event : key.pollEvents()) {
				if (event.kind() == StandardWatchEventKinds.OVERFLOW) continue;

				refresh();
				break;
			}

			keyValid = key.reset();
		}

		super.extractWidgetRenderState(pAbstractSelectionList0, pInt1, pInt2, pFloat3);
	}

	public void close() throws IOException {
		if (key != null) {
			key.cancel();
		}

		if (watcher != null) {
			watcher.close();
		}
	}

	@Override
	protected void extractListBackground(GuiGraphicsExtractor pAbstractSelectionList0) {
		if (screen.listTransition.getAsFloat() < 0.02f) return;
		pAbstractSelectionList0.blit(
			RenderPipelines.GUI_TEXTURED,
			MENU_LIST_BACKGROUND,
			this.getX(),
			this.getY() - 2,
			(float) this.getRight(),
			(float) (this.getBottom() + (int) this.scrollAmount()),
			this.getWidth(),
			this.getHeight(),
			32,
			32
		);
	}

	@Override
	protected void extractListSeparators(GuiGraphicsExtractor pAbstractSelectionList0) {
		Identifier header = this.minecraft.level == null ? Screen.HEADER_SEPARATOR : Screen.INWORLD_HEADER_SEPARATOR;
		Identifier footer = this.minecraft.level == null ? Screen.FOOTER_SEPARATOR : Screen.INWORLD_FOOTER_SEPARATOR;
		pAbstractSelectionList0.blit(RenderPipelines.GUI_TEXTURED, header, this.getX(), this.getY() - 2, 0.0F, 0.0F, this.getWidth(), 2, 32, 2);
		pAbstractSelectionList0.blit(RenderPipelines.GUI_TEXTURED, footer, this.getX(), this.getBottom(), 0.0F, 0.0F, this.getWidth(), 2, 32, 2);
	}

	@Override
	public int getRowWidth() {
		return Math.min(308, width - 50);
	}

	@Override
	public int getRowTop(int index) {
		return super.getRowTop(index) + 2;
	}

	@Override
	protected void extractSelection(GuiGraphicsExtractor guiGraphics, BaseEntry entry, int borderColor) {
		int x0 = entry.getX();
		int y0 = entry.getY();
		int x1 = x0 + entry.getWidth();
		int y1 = y0 + entry.getHeight();
		guiGraphics.fill(x0, y0, x1, y0 + 1, borderColor);
		guiGraphics.fill(x0, y1 - 1, x1, y1, borderColor);
		guiGraphics.fill(x0, y0 + 1, x0 + 1, y1 - 1, borderColor);
		guiGraphics.fill(x1 - 1, y0 + 1, x1, y1 - 1, borderColor);
		guiGraphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0x78000000);
	}

	/**
	 * Only shader packs are selectable. {@link AbstractSelectionList#setFocused} selects every row that gains
	 * focus, which put the black {@code renderSelection} box under the button rows and made
	 * {@link ShaderPackScreen#applyChanges()} drop the chosen pack after the toggle was clicked.
	 */
	@Override
	public @Nullable BaseEntry getSelected() {
		BaseEntry entry = super.getSelected();
		if (entry instanceof ShaderPackEntry) {
			return entry;
		}
		return this.selectedPack != null ? this.selectedPack : this.applied;
	}

	@Override
	public void setSelected(@Nullable BaseEntry entry) {
		if (entry instanceof ShaderPackEntry spe) {
			this.selectedPack = spe;
			super.setSelected(entry);
		} else if (entry == null) {
			super.setSelected(null);
		}
	}

	public void refresh() {
		this.clearEntries();

		List<String> names;

		try {
			names = PryzmaShaders.getShaderpacksDirectoryManager().enumerate();
		} catch (Throwable e) {
			PryzmaShaders.logger.error("Error reading files while constructing selection UI", e);

			// Not translating this since it's going to be seen very rarely,
			// We're just trying to get more information on a seemingly untraceable bug:
			// - upstream issue #785
			this.addLabelEntries(
				Component.empty(),
				Component.literal("There was an error reading your shaderpacks directory")
					.withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
				Component.empty(),
				Component.literal("Check your logs for more information."),
				Component.literal("Please file an issue report including a log file."),
				Component.literal("If you are able to identify the file causing this, " +
					"please include it in your report as well."),
				Component.literal("Note that this might be an issue with folder " +
					"permissions; ensure those are correct first.")
			);

			return;
		}

		this.addEntry(topButtonRow);

		if (names.isEmpty()) {
			this.addEntry(downloadButton);
		}

		// Only allow the enable/disable shaders button if the user has
		// added a shader pack. Otherwise, the button will be disabled.
		topButtonRow.setAllowEnableShadersButton(!names.isEmpty());

		int index = 0;
		String selectedName = PryzmaShaders.getShaderConfig().getShaderPackName().orElse(null);
		ShaderPackEntry selectedPack = null;

		for (String name : names) {
			index++;
			ShaderPackEntry entry = addPackEntry(index, name);
			if (name.equals(selectedName)) {
				selectedPack = entry;
			}
		}
		if (selectedPack != null) {
			setSelected(selectedPack);
			setFocused(selectedPack);
			centerScrollOn(selectedPack);
			setApplied(selectedPack);
		}

		this.addLabelEntries(PACK_LIST_LABEL);
	}

	public ShaderPackEntry addPackEntry(int index, String name) {
		ShaderPackEntry entry = new ShaderPackEntry(index, this, name);
		this.addEntry(entry);
		return entry;
	}

	public void addLabelEntries(Component... lines) {
		for (Component text : lines) {
			this.addEntry(new LabelEntry(text));
		}
	}

	public void select(String name) {
		for (int i = 0; i < getItemCount(); i++) {
			BaseEntry entry = children().get(i);

			if (entry instanceof ShaderPackEntry && ((ShaderPackEntry) entry).packName.equals(name)) {
				setSelected(entry);

				return;
			}
		}
	}

	public ShaderPackEntry getApplied() {
		return this.applied;
	}

	public void setApplied(ShaderPackEntry entry) {
		this.applied = entry;
	}

	public TopButtonRowEntry getTopButtonRow() {
		return topButtonRow;
	}

	public static abstract class BaseEntry extends AbstractSelectionList.Entry<BaseEntry> {
		protected BaseEntry() {
		}
	}

	public static class LabelEntry extends BaseEntry {
		private final Component label;

		public LabelEntry(Component label) {
			this.label = label;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, boolean hovered, float tickDelta) {
			int x = getX();
			int y = getY();
			int entryWidth = getWidth();
			int entryHeight = getHeight();
			guiGraphics.centeredText(Minecraft.getInstance().font, label, x + entryWidth / 2, y + (entryHeight - 8) / 2, 0xFFC2C2C2);
		}
	}

	/**
	 * A row backed by a vanilla {@link Button} for hit-testing, click sound and Enter/Space handling,
	 * rendered in original Iris's translucent monochrome style so the shader preview remains visible behind the list.
	 */
	public abstract static class ButtonEntry extends BaseEntry {
		protected final Button button;

		protected ButtonEntry(Component message) {
			this.button = Button.builder(message, b -> this.onPress()).build();
		}

		protected abstract void onPress();

		@Override
		public void extractContent(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, boolean hovered, float tickDelta) {
			int x = getX();
			int y = getY();
			int entryWidth = getWidth();
			int entryHeight = getHeight();
			this.button.setRectangle(entryWidth, entryHeight, x, y);
			this.button.setFocused(this.isFocused());
			boolean highlighted = this.button.active && (hovered || this.isFocused());
			GuiUtil.drawTranslucentButton(guiGraphics, x, y, entryWidth, entryHeight, highlighted, !this.button.active);
			int textColor = this.button.active ? (highlighted ? 0xFFFFFFFF : 0xFFE0E0E0) : 0xFFA0A0A0;
			guiGraphics.centeredText(Minecraft.getInstance().font, this.button.getMessage(), x + entryWidth / 2, y + (entryHeight - 8) / 2, textColor);
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
			return this.button.mouseClicked(event, doubleClick);
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			return this.button.keyPressed(event);
		}

		@Nullable
		@Override
		public ComponentPath nextFocusPath(FocusNavigationEvent event) {
			return this.button.active && !this.isFocused() ? ComponentPath.leaf(this) : null;
		}

		@Override
		public ScreenRectangle getRectangle() {
			return this.button.getRectangle();
		}
	}

	public static class TopButtonRowEntry extends ButtonEntry {
		private static final Component NONE_PRESENT_LABEL = Component.translatable("options.pryzma.shaders.nonePresent");
		private static final Component SHADERS_DISABLED_LABEL = Component.translatable("options.pryzma.shaders.disabled");
		private static final Component SHADERS_ENABLED_LABEL = Component.translatable("options.pryzma.shaders.enabled");

		private final ShaderPackSelectionList list;

		public boolean shadersEnabled;

		public TopButtonRowEntry(ShaderPackSelectionList list, boolean shadersEnabled) {
			super(CommonComponents.EMPTY);
			this.list = list;
			this.shadersEnabled = shadersEnabled;
			this.updateMessage();
		}

		@Override
		protected void onPress() {
			this.setShadersEnabled(!this.shadersEnabled);
		}

		public void setShadersEnabled(boolean shadersEnabled) {
			this.shadersEnabled = shadersEnabled;
			this.updateMessage();
			this.list.screen.refreshScreenSwitchButton();
		}

		/**
		 * With no packs installed the toggle is an inactive vanilla button: disabled sprite, grey label, not focusable.
		 */
		public void setAllowEnableShadersButton(boolean allow) {
			this.button.active = allow;
			this.updateMessage();
		}

		private void updateMessage() {
			this.button.setMessage(!this.button.active ? NONE_PRESENT_LABEL : this.shadersEnabled ? SHADERS_ENABLED_LABEL : SHADERS_DISABLED_LABEL);
		}
	}

	private static class PinnedEntry extends ButtonEntry {
		private final Runnable onClick;

		PinnedEntry(Component label, Runnable onClick) {
			super(label);
			this.onClick = onClick;
		}

		@Override
		protected void onPress() {
			this.onClick.run();
		}
	}

	public class ShaderPackEntry extends BaseEntry {
		private final String packName;
		private final ShaderPackSelectionList list;
		private final int index;
		private ScreenRectangle bounds;
		private boolean focused;

		public ShaderPackEntry(int index, ShaderPackSelectionList list, String packName) {
			this.bounds = ScreenRectangle.empty();
			this.packName = packName;
			this.list = list;
			this.index = index;
		}

		@Override
		public ScreenRectangle getRectangle() {
			return bounds;
		}

		public boolean isApplied() {
			return list.getApplied() == this;
		}

		public boolean isSelected() {
			return list.getSelected() == this;
		}

		public String getPackName() {
			return packName;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, boolean hovered, float tickDelta) {
			int x = getX();
			int y = getY();
			int entryWidth = getWidth();
			int entryHeight = getHeight();
			this.bounds = new ScreenRectangle(x, y, entryWidth, entryHeight);
			Font font = Minecraft.getInstance().font;
			int color = 0xFFFFFFFF;
			String name = packName;

			if (hovered) {
				GuiUtil.drawTranslucentButton(guiGraphics, x, y, entryWidth, entryHeight, true, false);
			}

			boolean shadersEnabled = list.getTopButtonRow().shadersEnabled;

			if (font.width(Component.literal(name).withStyle(ChatFormatting.BOLD)) > this.list.getRowWidth() - 3) {
				name = font.plainSubstrByWidth(name, this.list.getRowWidth() - 8) + "...";
			}

			MutableComponent text = Component.literal(name);

			if (this.isMouseOver(mouseX, mouseY)) {
				text = text.withStyle(ChatFormatting.BOLD);
			}

			if (shadersEnabled && this.isApplied()) {
				color = 0xFFFFF263;
			}

			if (!shadersEnabled && !this.isMouseOver(mouseX, mouseY)) {
				color = 0xFFA2A2A2;
			}

			guiGraphics.centeredText(font, text, x + entryWidth / 2, y + (entryHeight - 8) / 2, color);
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
			if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
				return false;
			}
			boolean res = doThing();
			if (doubleClick) {
				ShaderPackSelectionList.this.screen.applyChanges();
			}
			return res;
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (event.key() != InputConstants.KEY_RETURN) {
				return false;
			}
			return doThing();
		}

		private boolean doThing() {
			boolean didAnything = false;

			// UX: If shaders are disabled, then clicking a shader in the list will also
			//     enable shaders on apply. Previously, it was not possible to select
			//     a pack when shaders were disabled, but this was a source of confusion
			//     - people did not realize that they needed to enable shaders before
			//     selecting a shader pack.
			if (!list.getTopButtonRow().shadersEnabled) {
				list.getTopButtonRow().setShadersEnabled(true);
				didAnything = true;
			}

			this.list.setSelected(this);
			this.list.setApplied(this);
			this.list.selectedPack = this;
			didAnything = true;

			return didAnything;
		}

		@Nullable
		@Override
		public ComponentPath nextFocusPath(FocusNavigationEvent pGuiEventListener0) {
			return (!isFocused()) ? ComponentPath.leaf(this) : null;
		}


		public boolean isFocused() {
			return this.list.getFocused() == this;
		}
	}
}
