package elgatopro300.irlcal.ui.panels.editor;

import elgatopro300.irlcal.gizmo.LightGizmo;
import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.dock.EditorFrame;
import elgatopro300.irlcal.ui.state.EditorSessionState;

/** Buttons over the top right corner of the view: how the camera turns, the icons of the lights and the timeline. */
public class ViewportStrip
{
    private static final int MARGIN = 6;
    private static final int BUTTON = 20;
    private static final int COUNT = 3;

    private final EditorSessionState session;

    public ViewportStrip(EditorSessionState session)
    {
        this.session = session;
    }

    /** Returns the tooltip of the button under the cursor, or null. */
    public String render(UIContext ctx)
    {
        int x = this.left();
        int y = this.session.frame.viewY + MARGIN;
        int hovered = this.buttonAt(ctx.mouseX, ctx.mouseY);

        UITheme.drawSurfacePanel(ctx, x, y, COUNT * BUTTON, BUTTON);

        for (int i = 0; i < COUNT; i++)
        {
            boolean active = this.isActive(i);
            int color = active || hovered == i ? UITheme.TEXT_ACTIVE : UITheme.TEXT_SECONDARY;

            UITheme.drawIconButton(ctx, x + i * BUTTON + 1, y + 1, BUTTON - 2, BUTTON - 2, this.icon(i), color, active, hovered == i);
        }

        return switch (hovered)
        {
            case 0 -> UIKeys.ORBIT_CAMERA.get();
            case 1 -> UIKeys.LIGHT_ICONS.get();
            case 2 -> UIKeys.TIMELINE.get();
            default -> null;
        };
    }

    public boolean mouseClicked(int mx, int my, int btn)
    {
        int button = btn == 0 ? this.buttonAt(mx, my) : -1;

        switch (button)
        {
            case 0 -> this.session.orbitCamera = !this.session.orbitCamera;
            case 1 -> LightGizmo.INSTANCE.setRenderLightIcons(!LightGizmo.INSTANCE.isRenderLightIcons());
            case 2 ->
            {
                this.session.layout.showTimeline = !this.session.layout.showTimeline;
                this.session.saveLayout();
            }
            default ->
            {}
        }

        return button >= 0;
    }

    private boolean isActive(int button)
    {
        return switch (button)
        {
            case 0 -> this.session.orbitCamera;
            case 1 -> LightGizmo.INSTANCE.isRenderLightIcons();
            default -> this.session.layout.showTimeline;
        };
    }

    private Icon icon(int button)
    {
        return switch (button)
        {
            case 0 -> Icons.ORBIT;
            case 1 -> LightGizmo.INSTANCE.isRenderLightIcons() ? Icons.VISIBLE : Icons.INVISIBLE;
            default -> Icons.FILM;
        };
    }

    private int buttonAt(int mx, int my)
    {
        int x = this.left();
        int y = this.session.frame.viewY + MARGIN;

        return mx >= x && mx < x + COUNT * BUTTON && my >= y && my < y + BUTTON ? (mx - x) / BUTTON : -1;
    }

    private int left()
    {
        EditorFrame frame = this.session.frame;

        return frame.viewX + frame.viewW - MARGIN - COUNT * BUTTON;
    }
}
