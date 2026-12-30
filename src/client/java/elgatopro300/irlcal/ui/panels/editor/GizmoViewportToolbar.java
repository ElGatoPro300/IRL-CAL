package elgatopro300.irlcal.ui.panels.editor;

import elgatopro300.irlcal.gizmo.GizmoMode;
import elgatopro300.irlcal.gizmo.GizmoSpace;
import elgatopro300.irlcal.gizmo.LightGizmo;
import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;

/**
 * Floating vertical viewport toolbar for gizmo mode, space, grid snap, and gizmo settings
 * (matches BBS CML 3.0 {@code FilmGizmoToolbar}).
 */
public class GizmoViewportToolbar
{
    private static final int MARGIN = 6;
    private static final int BAR_W = 20;
    private static final int BTN_H = 20;

    private static final GizmoMode[] MODES = {
        GizmoMode.TRANSLATE,
        GizmoMode.SCALE,
        GizmoMode.ROTATE,
        GizmoMode.COMBINED,
        GizmoMode.TOP
    };

    /* The buttons after the modes */
    private static final int SPACE = 5;
    private static final int SNAP = 6;
    private static final int SETTINGS = 7;
    private static final int COUNT = 8;

    private static final IKey[] MODE_LABELS = {
        UIKeys.GIZMO_MODE_MOVE,
        UIKeys.GIZMO_MODE_SCALE,
        UIKeys.GIZMO_MODE_ROTATE,
        UIKeys.GIZMO_MODE_COMBINED,
        UIKeys.GIZMO_MODE_TOP
    };

    private static Icon iconForMode(GizmoMode mode)
    {
        return switch (mode)
        {
            case TRANSLATE -> Icons.ALL_DIRECTIONS;
            case SCALE -> Icons.SCALE;
            case ROTATE -> Icons.ARC;
            case COMBINED -> Icons.SHAPES;
            case TOP -> Icons.SPHERE;
        };
    }

    /** Draws it as a column, or as more of them when the view is too short for one. */
    public void render(UIContext ctx, int viewportX, int viewportY, int viewportH)
    {
        int x = viewportX + MARGIN;
        int y = viewportY + MARGIN;
        int rows = rows(viewportH);
        int columns = (COUNT + rows - 1) / rows;
        int hovered = buttonAt(ctx.mouseX, ctx.mouseY, x, y, rows);

        UITheme.drawSurfacePanel(ctx, x, y, columns * BAR_W, rows * BTN_H);

        for (int i = 0; i < COUNT; i++)
        {
            this.drawButton(ctx, x + i / rows * BAR_W, y + i % rows * BTN_H, icon(i), isActive(i), hovered == i);
        }

        if (hovered >= 0)
        {
            String tooltip = label(hovered);
            int tw = CalPlatform.textWidth(tooltip);
            int tx = x + columns * BAR_W + 4;
            int ty = y + hovered % rows * BTN_H + 2;

            ctx.batcher.box(tx + 1, ty + 1, tx + tw + 11, ty + 17, 0x66000000);
            ctx.batcher.box(tx, ty, tx + tw + 10, ty + 16, UITheme.SURFACE_RECESSED);
            ctx.batcher.outline(tx, ty, tx + tw + 10, ty + 16, UITheme.OUTLINE_RAISED, 1);
            ctx.batcher.text(tooltip, tx + 5, ty + 4, UITheme.TEXT_PRIMARY);
        }
    }

    /**
     * Handles toolbar clicks, returning true when consumed.
     */
    public boolean mouseClicked(int mx, int my, int btn, int viewportX, int viewportY, int viewportH, Runnable onOpenGizmoSettings)
    {
        int button = btn == 0 ? buttonAt(mx, my, viewportX + MARGIN, viewportY + MARGIN, rows(viewportH)) : -1;

        if (button < 0)
        {
            return false;
        }

        if (button == SPACE)
        {
            LightGizmo.INSTANCE.toggleSpace();
        }
        else if (button == SNAP)
        {
            LightGizmo.INSTANCE.setSnapToGrid(!LightGizmo.INSTANCE.isSnapToGrid());
        }
        else if (button == SETTINGS)
        {
            onOpenGizmoSettings.run();
        }
        else
        {
            LightGizmo.INSTANCE.setMode(MODES[button]);
        }

        return true;
    }

    private static int rows(int viewportH)
    {
        return Math.max(1, Math.min(COUNT, (viewportH - MARGIN * 2) / BTN_H));
    }

    private static int buttonAt(int mx, int my, int x, int y, int rows)
    {
        if (mx < x || my < y || my >= y + rows * BTN_H)
        {
            return -1;
        }

        int index = (mx - x) / BAR_W * rows + (my - y) / BTN_H;

        return index < COUNT ? index : -1;
    }

    private static boolean isActive(int button)
    {
        return switch (button)
        {
            case SPACE -> LightGizmo.INSTANCE.getSpace() == GizmoSpace.LOCAL;
            case SNAP -> LightGizmo.INSTANCE.isSnapToGrid();
            case SETTINGS -> false;
            default -> LightGizmo.INSTANCE.getMode() == MODES[button];
        };
    }

    private static Icon icon(int button)
    {
        return switch (button)
        {
            case SPACE -> isActive(SPACE) ? Icons.SPACE_LOCAL : Icons.SPACE_GLOBAL;
            case SNAP -> Icons.CHECKMARK;
            case SETTINGS -> Icons.GEAR;
            default -> iconForMode(MODES[button]);
        };
    }

    private static String label(int button)
    {
        return (switch (button)
        {
            case SPACE -> isActive(SPACE) ? UIKeys.GIZMO_SPACE_LOCAL : UIKeys.GIZMO_SPACE_GLOBAL;
            case SNAP -> UIKeys.GIZMO_SNAP;
            case SETTINGS -> UIKeys.GIZMO_TAB;
            default -> MODE_LABELS[button];
        }).get();
    }

    private void drawButton(UIContext ctx, int x, int y, Icon icon, boolean active, boolean hover)
    {
        int iconColor = active ? UITheme.TEXT_ACTIVE : (hover ? UITheme.TEXT_PRIMARY : UITheme.withAlpha(UITheme.TEXT_ACTIVE, 0.55F));

        UITheme.drawIconButton(ctx, x + 1, y + 1, BAR_W - 2, BTN_H - 2, icon, iconColor, active, hover);
    }
}
