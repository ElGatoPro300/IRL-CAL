package elgatopro300.irlcal.ui.panels.editor;

import elgatopro300.irlcal.graphics.WorldCapture;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.animation.UIAnimatedValue;
import elgatopro300.irlcal.ui.dock.EditorFrame;
import elgatopro300.irlcal.ui.dock.EditorLayout;

/**
 * Lays the editor out every frame: grows the world into its view when the editor opens, slides
 * the settings and the timeline, and lets the user drag their borders.
 */
public class EditorFrameController
{
    private static final int VIEW_PADDING = 8;
    private static final int BORDER_REACH = 3;

    private final EditorLayout layout;
    private final EditorFrame frame;
    private final UIAnimatedValue open = new UIAnimatedValue();
    private final UIAnimatedValue settings = new UIAnimatedValue();
    private final UIAnimatedValue timeline = new UIAnimatedValue();

    private boolean started;
    private boolean draggingSettings;
    private boolean draggingTimeline;

    public EditorFrameController(EditorLayout layout, EditorFrame frame)
    {
        this.layout = layout;
        this.frame = frame;
    }

    public void update(int w, int h, boolean closing, boolean hasLight)
    {
        if (!this.started)
        {
            this.started = true;
            this.open.snap(0F);
        }

        float settingsW = this.layout.showSettings ? this.layout.settingsWidth(w) : 0F;
        float timelineH = this.layout.showTimeline && hasLight ? this.layout.timelineHeight(h) : 0F;

        /* A border follows the cursor while it is dragged, instead of easing behind it */
        if (this.draggingSettings)
        {
            this.settings.snap(settingsW);
        }

        if (this.draggingTimeline)
        {
            this.timeline.snap(timelineH);
        }

        float opened = this.open.update(closing ? 0F : 1F);

        settingsW = this.settings.update(settingsW) * opened;
        timelineH = this.timeline.update(timelineH) * opened;

        this.frame.framed = WorldCapture.INSTANCE.isReady();
        this.frame.compute(
            w,
            h,
            this.layout.swappedSides,
            Math.round(settingsW),
            Math.round(timelineH),
            Math.round(EditorStatusBar.HEIGHT * opened),
            Math.round(VIEW_PADDING * opened)
        );
    }

    public boolean isFullyClosed()
    {
        return this.started && this.open.getCurrent() <= 0.01F;
    }

    /** Draws the world inside its view. Without a copy of it, the game already drew it behind the editor. */
    public void renderView(UIContext ctx)
    {
        EditorFrame frame = this.frame;

        if (frame.framed)
        {
            ctx.batcher.box(0, 0, frame.windowW, frame.windowH, UITheme.surfaceDarkest());
            WorldCapture.INSTANCE.render(ctx.batcher, frame.viewX, frame.viewY, frame.viewW, frame.viewH);
        }

        int color = UITheme.withAlpha(UITheme.primaryColor(), this.open.getCurrent());

        ctx.batcher.outline(frame.viewX - 1, frame.viewY - 1, frame.viewX + frame.viewW + 1, frame.viewY + frame.viewH + 1, color, 1);
    }

    public void renderBorders(UIContext ctx)
    {
        EditorFrame frame = this.frame;
        boolean settingsActive = this.draggingSettings || this.isOverSettingsBorder(ctx.mouseX, ctx.mouseY);
        boolean timelineActive = this.draggingTimeline || this.isOverTimelineBorder(ctx.mouseX, ctx.mouseY);

        if (settingsActive)
        {
            int x = this.settingsBorder();

            ctx.batcher.box(x - 1, 0, x + 1, frame.windowH, borderColor(this.draggingSettings));
        }

        if (timelineActive)
        {
            ctx.batcher.box(frame.cellX, frame.timelineY - 1, frame.cellX + frame.cellW, frame.timelineY + 1, borderColor(this.draggingTimeline));
        }
    }

    public boolean mouseClicked(int mx, int my, int btn)
    {
        if (btn != 0)
        {
            return false;
        }

        this.draggingSettings = this.isOverSettingsBorder(mx, my);
        this.draggingTimeline = !this.draggingSettings && this.isOverTimelineBorder(mx, my);

        return this.draggingSettings || this.draggingTimeline;
    }

    public boolean mouseDragged(double mx, double my)
    {
        if (this.draggingSettings)
        {
            this.layout.settingsW = (int) (this.layout.swappedSides ? mx : this.frame.windowW - mx);
            this.layout.settingsW = this.layout.settingsWidth(this.frame.windowW);
        }
        else if (this.draggingTimeline)
        {
            this.layout.timelineH = (int) (this.frame.statusY - my);
            this.layout.timelineH = this.layout.timelineHeight(this.frame.windowH);
        }

        return this.draggingSettings || this.draggingTimeline;
    }

    /** True when a border was let go, so the new sizes have to be saved. */
    public boolean mouseReleased()
    {
        boolean dragging = this.draggingSettings || this.draggingTimeline;

        this.draggingSettings = false;
        this.draggingTimeline = false;

        return dragging;
    }

    private int settingsBorder()
    {
        return this.layout.swappedSides ? this.frame.settingsW : this.frame.settingsX;
    }

    private boolean isOverSettingsBorder(int mx, int my)
    {
        return this.frame.settingsW > 0 && Math.abs(mx - this.settingsBorder()) <= BORDER_REACH && my >= 0 && my < this.frame.windowH;
    }

    private boolean isOverTimelineBorder(int mx, int my)
    {
        return this.frame.timelineH > 0
            && mx >= this.frame.cellX && mx < this.frame.cellX + this.frame.cellW
            && Math.abs(my - this.frame.timelineY) <= BORDER_REACH;
    }

    private static int borderColor(boolean dragging)
    {
        return dragging ? UITheme.primaryColor() : UITheme.withAlpha(UITheme.primaryColor(), 0.55F);
    }
}
