package elgatopro300.irlcal.ui.panels;

import elgatopro300.irlcal.gizmo.LightGizmo;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.platform.CalInputKeys;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIElement;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.animation.UIAnimatedValue;
import elgatopro300.irlcal.ui.camera.EditorCamera;
import elgatopro300.irlcal.ui.dock.EditorFrame;
import elgatopro300.irlcal.ui.dock.EditorTab;
import elgatopro300.irlcal.ui.elements.popup.UIPopupMenu;
import elgatopro300.irlcal.ui.panels.editor.EditorFrameController;
import elgatopro300.irlcal.ui.panels.editor.EditorLightActions;
import elgatopro300.irlcal.ui.panels.editor.EditorSettingsPopup;
import elgatopro300.irlcal.ui.panels.editor.EditorStatusBar;
import elgatopro300.irlcal.ui.panels.editor.EditorTabStrip;
import elgatopro300.irlcal.ui.panels.editor.EditorToolsPanel;
import elgatopro300.irlcal.ui.panels.editor.GizmoGestureHud;
import elgatopro300.irlcal.ui.panels.editor.GizmoViewportToolbar;
import elgatopro300.irlcal.ui.panels.editor.LightOutlinerPanel;
import elgatopro300.irlcal.ui.panels.editor.ViewportContextMenu;
import elgatopro300.irlcal.ui.panels.editor.ViewportStrip;
import elgatopro300.irlcal.ui.panels.timeline.AnimationEditorPanel;
import elgatopro300.irlcal.ui.state.EditorSessionState;

/**
 * Root of the light editor: the world inside a view with the timeline below, and the settings
 * in tabs beside it. Only sends the input and the drawing to the panel of each part.
 */
public class UIEditorPanel extends UIElement
{
    private static final int PATCHER_W = 450;
    private static final int PATCHER_H = 300;
    private static final int SCREEN_MARGIN = 4;
    private static final int CATEGORY_KEYBINDS = 2;
    private static final int CATEGORY_GIZMO = 8;

    private final EditorSessionState session;
    private final EditorFrame frame;
    private final EditorCamera camera;
    private final EditorFrameController frameController;
    private final EditorTabStrip tabStrip;
    private final EditorToolsPanel toolsPanel;
    private final LightOutlinerPanel outlinerPanel = new LightOutlinerPanel();
    private final GizmoViewportToolbar gizmoToolbar = new GizmoViewportToolbar();
    private final ViewportStrip viewportStrip;
    private final EditorStatusBar statusBar = new EditorStatusBar();
    private final EditorSettingsPopup settingsPopup = new EditorSettingsPopup();
    private final UIShaderPatcherPanel patcherPanel = new UIShaderPatcherPanel(this::closePatcher);
    private final UIAnimatedValue patcherScale = new UIAnimatedValue();

    private boolean closing;
    private boolean patcherOpen;
    private boolean timelinePressed;
    private LightInspectorPanel inspectorPanel;
    private AnimationEditorPanel timelinePanel;
    private LightInstance lastSelected;

    public UIEditorPanel(EditorSessionState session, EditorCamera camera)
    {
        this.session = session;
        this.session.loadLayout();
        this.frame = session.frame;
        this.camera = camera;
        this.frameController = new EditorFrameController(session.layout, session.frame);
        this.tabStrip = new EditorTabStrip(this::openTab, this.camera::focus);
        this.toolsPanel = new EditorToolsPanel(session, this.settingsPopup::open, () -> this.settingsPopup.openCategory(CATEGORY_KEYBINDS), this::openPatcher);
        this.viewportStrip = new ViewportStrip(session);

        UndoManager.setRestoreListener(this::rebuildLightPanels);
        this.rebuildLightPanels();
    }

    /** Starts the closing animation. */
    public void close()
    {
        this.closing = true;
    }

    public boolean isClosing()
    {
        return this.closing;
    }

    public boolean isFullyClosed()
    {
        return this.closing && this.frameController.isFullyClosed();
    }

    public void closeContextMenu()
    {
        this.session.popups.close();
    }

    /** True while the keys go to the interface, so they do not move the camera nor the gizmo. */
    public boolean isUsingKeys()
    {
        return this.settingsPopup.isVisible()
            || this.patcherOpen
            || this.isSearching()
            || this.session.trackpads.isActive()
            || this.session.popups.isTyping()
            || this.isTypingInPanel();
    }

    @Override
    public void render(UIContext ctx)
    {
        LightInstance selected = LightGizmo.INSTANCE.getSelectedLight();

        if (selected != this.lastSelected)
        {
            this.rebuildLightPanels();
        }

        this.frameController.update(this.w, this.h, this.closing, selected != null);
        LightGizmo.INSTANCE.getState().viewScale = this.frame.shrink();
        this.frameController.renderView(ctx);

        String tooltip = this.closing ? null : this.viewportStrip.render(ctx);

        if (!this.closing)
        {
            this.gizmoToolbar.render(ctx, this.frame.viewX, this.frame.viewY, this.frame.viewH);
            GizmoGestureHud.render(ctx, this.frame.viewX, this.frame.viewY, this.frame.viewW, this.frame.viewH);
        }

        if (this.frame.timelineH > 0 && this.timelinePanel != null)
        {
            this.timelinePanel.resize(this.frame.cellX, this.frame.timelineY, this.frame.cellW, this.frame.timelineH);
            this.timelinePanel.render(ctx);
        }

        this.statusBar.renderStatusBar(ctx, this.session, this.frame.cellX, this.frame.cellW, this.frame.statusY);

        if (this.frame.settingsW > 0)
        {
            String tabTooltip = this.renderSettings(ctx, selected);

            tooltip = tabTooltip == null ? tooltip : tabTooltip;
        }

        this.frameController.renderBorders(ctx);

        if (this.isTimelineOpen())
        {
            String timelineTooltip = this.timelinePanel.getTooltip();

            tooltip = timelineTooltip == null ? tooltip : timelineTooltip;
        }

        this.settingsPopup.render(ctx, this.session, this.w, this.h);
        this.renderPatcher(ctx);
        this.session.popups.render(ctx);

        if (tooltip != null && !this.settingsPopup.isVisible() && !this.patcherOpen)
        {
            UITheme.drawTooltip(ctx, tooltip, this.w, this.h);
        }
    }

    @Override
    public boolean mouseClicked(int mx, int my, int btn)
    {
        if (this.patcherOpen)
        {
            this.patcherPanel.mouseClicked(mx, my, btn);

            return true;
        }

        if (this.session.trackpads.mouseClicked(mx, my, btn))
        {
            return true;
        }

        if (this.settingsPopup.isVisible())
        {
            this.settingsPopup.mouseClicked(mx, my, btn, this.session, this.w, this.h);

            return true;
        }

        if (this.session.popups.mouseClicked(mx, my, btn) || this.frameController.mouseClicked(mx, my, btn))
        {
            return true;
        }

        this.outlinerPanel.unfocusSearch();

        if (this.frame.isInSettings(mx, my))
        {
            this.clickSettings(mx, my, btn);

            return true;
        }

        if (this.isTimelineOpen() && this.frame.isInTimeline(mx, my))
        {
            this.timelinePressed = true;
            this.timelinePanel.mouseClicked(mx, my, btn);

            return true;
        }

        if (!this.frame.isInView(mx, my))
        {
            return true;
        }

        return this.viewportStrip.mouseClicked(mx, my, btn)
            || this.gizmoToolbar.mouseClicked(mx, my, btn, this.frame.viewX, this.frame.viewY, this.frame.viewH, () -> this.settingsPopup.openCategory(CATEGORY_GIZMO))
            || btn == 1 && this.openViewMenu(mx, my);
    }

    @Override
    public boolean mouseReleased(int mx, int my, int btn)
    {
        if (this.session.trackpads.mouseReleased(btn) || this.patcherOpen)
        {
            return true;
        }

        if (this.frameController.mouseReleased())
        {
            this.session.saveLayout();

            return true;
        }

        if (this.settingsPopup.mouseReleased(mx, my, btn) || this.settingsPopup.isVisible())
        {
            return true;
        }

        if (this.session.popups.isOpen())
        {
            this.session.popups.mouseReleased(mx, my, btn);
        }

        if (this.timelinePressed)
        {
            this.timelinePressed = false;

            return this.timelinePanel != null && this.timelinePanel.mouseReleased(mx, my, btn);
        }

        return this.inspectorPanel != null && this.inspectorPanel.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy)
    {
        if (this.session.trackpads.mouseDragged(mx, btn) || this.frameController.mouseDragged(mx, my) || this.patcherOpen)
        {
            return true;
        }

        if (this.settingsPopup.isVisible())
        {
            return this.settingsPopup.mouseDragged(mx, my, btn, dx, dy, this.w);
        }

        if (this.session.popups.isOpen())
        {
            return this.session.popups.mouseDragged(mx, my, btn, dx, dy);
        }

        if (this.timelinePressed && this.timelinePanel != null)
        {
            this.timelinePanel.mouseDragged(mx, my, btn, dx, dy);

            return true;
        }

        return this.inspectorPanel != null && this.inspectorPanel.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean scroll(int mx, int my, double amount)
    {
        if (this.session.trackpads.scroll(amount))
        {
            return true;
        }

        if (this.patcherOpen)
        {
            this.patcherPanel.scroll(mx, my, amount);
        }
        else if (this.settingsPopup.isVisible())
        {
            this.settingsPopup.scroll(mx, my, amount, this.w, this.h);
        }
        else if (this.session.popups.isOpen())
        {
            this.session.popups.scroll(mx, my, amount);
        }
        else if (this.frame.isInSettings(mx, my))
        {
            this.scrollSettings(mx, my, amount);
        }
        else if (this.isTimelineOpen() && this.frame.isInTimeline(mx, my))
        {
            this.timelinePanel.scroll(mx, my, amount);
        }
        else if (this.frame.isInView(mx, my))
        {
            this.camera.scroll(LightGizmo.INSTANCE.getSelectedLight(), amount);
        }

        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers)
    {
        if (this.patcherOpen)
        {
            this.patcherOpen = keyCode != CalInputKeys.KEY_ESCAPE;

            return true;
        }

        if (this.session.trackpads.keyPressed(keyCode))
        {
            return true;
        }

        if (!this.settingsPopup.isVisible() && this.session.popups.isOpen())
        {
            this.session.popups.keyPressed(keyCode, scanCode, modifiers);

            return true;
        }

        if (!this.settingsPopup.isVisible() && this.isTypingInPanel())
        {
            return this.inspectorPanel.keyPressed(keyCode, scanCode, modifiers)
                || this.timelinePanel.keyPressed(keyCode, scanCode, modifiers);
        }

        if (!this.settingsPopup.isVisible() && this.isSearching())
        {
            return this.outlinerPanel.keyPressed(keyCode);
        }

        boolean ctrl = CalPlatform.hasControlDown();

        if (ctrl && keyCode == CalInputKeys.KEY_Z)
        {
            UndoManager.undo();

            return true;
        }

        if (ctrl && keyCode == CalInputKeys.KEY_Y)
        {
            UndoManager.redo();

            return true;
        }

        if (this.settingsPopup.keyPressed(keyCode, this.session))
        {
            return true;
        }

        if (keyCode == CalInputKeys.KEY_F8)
        {
            CalPlatform.closeCurrentScreen();

            return true;
        }

        if (keyCode == CalInputKeys.KEY_F1)
        {
            this.session.layout.showSettings = !this.session.layout.showSettings;
            this.session.saveLayout();

            return true;
        }

        if (keyCode == CalInputKeys.KEY_TAB)
        {
            this.openTab(this.session.tab.next(CalPlatform.hasShiftDown() ? -1 : 1));

            return true;
        }

        return this.inspectorPanel != null && this.inspectorPanel.keyPressed(keyCode, scanCode, modifiers)
            || this.isTimelineOpen() && this.timelinePanel.keyPressed(keyCode, scanCode, modifiers)
            || EditorLightActions.keyPressed(this.session, ctrl, keyCode)
            || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char character, int modifiers)
    {
        if (this.patcherOpen || this.session.trackpads.charTyped(character))
        {
            return true;
        }

        if (this.settingsPopup.isVisible())
        {
            return this.settingsPopup.charTyped(character, modifiers);
        }

        if (this.session.popups.isOpen())
        {
            this.session.popups.charTyped(character, modifiers);

            return true;
        }

        return this.isSearching() && this.outlinerPanel.charTyped(character)
            || this.inspectorPanel != null && this.inspectorPanel.charTyped(character, modifiers)
            || this.isTimelineOpen() && this.timelinePanel.charTyped(character, modifiers)
            || super.charTyped(character, modifiers);
    }

    private void rebuildLightPanels()
    {
        LightInstance selected = LightGizmo.INSTANCE.getSelectedLight();

        this.session.trackpads.clear();
        this.session.popups.close();
        this.timelinePressed = false;
        this.inspectorPanel = selected == null ? null : new LightInspectorPanel(selected, this.session, () -> {});
        this.timelinePanel = selected == null ? null : new AnimationEditorPanel(selected, this.session);
        this.lastSelected = selected;
    }

    private boolean openViewMenu(int mx, int my)
    {
        UIPopupMenu menu = ViewportContextMenu.create(mx, my, this.frame);

        if (menu == null)
        {
            return false;
        }

        /* Changing the light closes what was open for the other one */
        if (LightGizmo.INSTANCE.getSelectedLight() != this.lastSelected)
        {
            this.rebuildLightPanels();
        }

        this.session.popups.open(menu);

        return true;
    }

    private void openTab(EditorTab tab)
    {
        this.session.trackpads.commit();
        this.session.tab = tab;

        if (tab == EditorTab.ANIMATION && !this.session.layout.showTimeline)
        {
            this.session.layout.showTimeline = true;
            this.session.saveLayout();
        }
    }

    private String renderSettings(UIContext ctx, LightInstance selected)
    {
        int x = this.frame.settingsX;
        int w = this.frame.settingsW;
        int contentX = x + EditorTabStrip.STRIP_W;
        int contentW = w - EditorTabStrip.STRIP_W;
        int contentY = EditorTabStrip.HEADER_H;

        ctx.batcher.clip(x, 0, w, this.h);

        String tooltip = this.tabStrip.render(ctx, this.session.tab, selected, x, w, this.h);

        if (this.session.tab == EditorTab.LIGHTS)
        {
            this.outlinerPanel.render(ctx, selected, contentX, contentW, 0, this.h, contentY);
        }
        else if (this.session.tab == EditorTab.TOOLS)
        {
            this.toolsPanel.render(ctx, contentX, contentY + 1, contentW, this.h - contentY - 1);
        }
        else if (this.inspectorPanel != null)
        {
            this.inspectorPanel.resize(contentX, contentY + 1, contentW, this.h - contentY - 1);
            this.inspectorPanel.render(ctx);

            if (this.session.tab == EditorTab.ANIMATION && this.isTimelineOpen() && this.timelinePanel.hasDetachedOptions())
            {
                int optionsY = contentY + 1 + this.inspectorPanel.getContentBottom();

                this.timelinePanel.renderOptions(ctx, contentX, optionsY, contentW, this.h - optionsY);
            }
        }
        else
        {
            this.renderNoLight(ctx, contentX, contentY, contentW);
        }

        ctx.batcher.unclip();

        return tooltip;
    }

    private void clickSettings(int mx, int my, int btn)
    {
        LightInstance selected = LightGizmo.INSTANCE.getSelectedLight();
        int contentX = this.frame.settingsX + EditorTabStrip.STRIP_W;
        int contentW = this.frame.settingsW - EditorTabStrip.STRIP_W;
        int contentY = EditorTabStrip.HEADER_H;

        if (this.tabStrip.mouseClicked(mx, my, btn, selected, this.frame.settingsX, this.frame.settingsW))
        {
            return;
        }

        if (this.session.tab == EditorTab.LIGHTS)
        {
            this.outlinerPanel.mouseClicked(mx, my, contentX, contentW, contentY, this.h);
        }
        else if (this.session.tab == EditorTab.TOOLS)
        {
            this.toolsPanel.mouseClicked(mx, my, btn, contentX, contentY + 1, contentW);
        }
        else if (this.isOverTimelineOptions(mx, my))
        {
            this.timelinePressed = true;
            this.timelinePanel.mouseClicked(mx, my, btn);
        }
        else if (this.inspectorPanel != null)
        {
            this.inspectorPanel.mouseClicked(mx, my, btn);
        }
    }

    private void scrollSettings(int mx, int my, double amount)
    {
        int contentX = this.frame.settingsX + EditorTabStrip.STRIP_W;
        int contentY = EditorTabStrip.HEADER_H;

        if (this.session.tab == EditorTab.LIGHTS)
        {
            this.outlinerPanel.scroll(mx, my, amount, contentX, this.frame.settingsW - EditorTabStrip.STRIP_W, contentY, this.h);
        }
        else if (this.session.tab == EditorTab.TOOLS)
        {
            this.toolsPanel.scroll(amount, this.h - contentY - 1);
        }
        else if (this.isOverTimelineOptions(mx, my))
        {
            this.timelinePanel.scroll(mx, my, amount);
        }
        else if (this.inspectorPanel != null)
        {
            this.inspectorPanel.scroll(mx, my, amount);
        }
    }

    private boolean isTimelineOpen()
    {
        return this.session.layout.showTimeline && this.timelinePanel != null;
    }

    private boolean isOverTimelineOptions(int mx, int my)
    {
        return this.isTimelineOpen() && this.timelinePanel.isInOptions(mx, my);
    }

    private boolean isSearching()
    {
        return this.session.tab == EditorTab.LIGHTS && this.outlinerPanel.isSearchFocused();
    }

    private boolean isTypingInPanel()
    {
        return this.inspectorPanel != null && this.inspectorPanel.isTyping()
            || this.isTimelineOpen() && this.timelinePanel.isTyping();
    }

    private void openPatcher()
    {
        this.patcherOpen = true;
        this.patcherPanel.reload();
    }

    private void closePatcher()
    {
        this.patcherOpen = false;
    }

    private void renderNoLight(UIContext ctx, int x, int y, int w)
    {
        int cx = x + w / 2;
        int cy = y + (this.h - y) / 2;
        String[] lines = { UIKeys.NO_LIGHT_SELECTED.get(), UIKeys.CLICK_ANY_LIGHT.get(), UIKeys.CLICK_IN_VIEWPORT.get() };

        ctx.batcher.icon(Icons.LIGHT, cx - Icons.LIGHT.w / 2, cy - 26, UITheme.withAlpha(UITheme.TEXT_ACTIVE, 0.22F));

        for (int i = 0; i < lines.length; i++)
        {
            String line = UITheme.trimToWidth(lines[i], w - 8);

            ctx.batcher.text(line, cx - CalPlatform.textWidth(line) / 2, cy - 4 + i * 13, i == 0 ? UITheme.TEXT_SECONDARY : UITheme.TEXT_MUTED);
        }
    }

    private void renderPatcher(UIContext ctx)
    {
        float scale = this.patcherScale.update(this.patcherOpen ? 1F : 0F);

        if (scale <= 0.01F)
        {
            return;
        }

        ctx.batcher.box(0, 0, this.w, this.h, UITheme.withAlpha(0xFF0B0B0E, 0.56F * scale));
        ctx.batcher.pushScaleCentered(this.w / 2F, this.h / 2F, scale);

        int width = Math.min(PATCHER_W, this.w - SCREEN_MARGIN * 2);
        int height = Math.min(PATCHER_H, this.h - SCREEN_MARGIN * 2);

        this.patcherPanel.resize((this.w - width) / 2, (this.h - height) / 2, width, height);
        this.patcherPanel.render(ctx);
        ctx.batcher.popTransform();
    }
}
