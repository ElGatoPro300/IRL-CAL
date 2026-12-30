package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.math.LightOrientationMath;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.UITrackpad;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;

/**
 * Collapsible inspector section with the position and the rotation of a light, and what can be done with both.
 */
public class TransformInspectorSection implements InspectorSection
{
    /** The world ends there. */
    private static final float MAX_POSITION = 30000000F;
    private static final float MAX_ROTATION = 360000F;
    private static final int BUTTON_RIGHT = 1;
    private static final int ICON_W = 20;

    private final LightInstance light;
    private final Runnable onUpdate;
    private final TransformMenu menu;
    private final UITrackpad[] position;
    private final UITrackpad[] rotation;

    private boolean expanded = true;
    private int bottom;
    private float animHeight = -1F;

    public TransformInspectorSection(LightInstance light, EditorSessionState session, Runnable onUpdate)
    {
        this.light = light;
        this.onUpdate = onUpdate;
        this.menu = new TransformMenu(light, session, onUpdate);
        this.position = new UITrackpad[] {
            new UITrackpad("X", (float) light.x, -MAX_POSITION, MAX_POSITION, val -> { this.light.x = val; this.onUpdate.run(); }),
            new UITrackpad("Y", (float) light.y, -MAX_POSITION, MAX_POSITION, val -> { this.light.y = val; this.onUpdate.run(); }),
            new UITrackpad("Z", (float) light.z, -MAX_POSITION, MAX_POSITION, val -> { this.light.z = val; this.onUpdate.run(); })
        };
        this.rotation = new UITrackpad[] {
            new UITrackpad("RX", light.rx, -MAX_ROTATION, MAX_ROTATION, val -> { this.light.rx = val; this.rotated(); }),
            new UITrackpad("RY", light.ry, -MAX_ROTATION, MAX_ROTATION, val -> { this.light.ry = val; this.rotated(); }),
            new UITrackpad("RZ", light.rz, -MAX_ROTATION, MAX_ROTATION, val -> { this.light.rz = val; this.rotated(); })
        };
    }

    @Override
    public float getOccupiedHeight()
    {
        return InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP + (int) Math.max(0F, this.animHeight);
    }

    @Override
    public int render(UIContext ctx, int x, int currentY, int w)
    {
        int rowStep = InspectorUiHelper.ELEMENT_H + InspectorUiHelper.GAP;

        this.animHeight = InspectorUiHelper.animateHeight(this.animHeight, this.expanded ? rowStep * (this.light.isDirectional() ? 4 : 2) : 0F);
        InspectorUiHelper.drawAccordionHeader(ctx, x, currentY, w, this.expanded, Icons.MOVE_TO, UITheme.TEXT_SECONDARY, UIKeys.TRANSFORM.get(), 0, 0);
        currentY += InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP;

        int animH = (int) this.animHeight;

        if (animH <= 0)
        {
            return currentY;
        }

        ctx.batcher.clip(x + 2, currentY, w - 4, animH);
        this.position[0].setValue((float) this.light.x);
        this.position[1].setValue((float) this.light.y);
        this.position[2].setValue((float) this.light.z);
        this.renderAxes(ctx, Icons.ALL_DIRECTIONS, this.position, x, currentY, w);

        int drawY = currentY + rowStep;

        if (this.light.isDirectional())
        {
            this.rotation[0].setValue(this.light.rx);
            this.rotation[1].setValue(this.light.ry);
            this.rotation[2].setValue(this.light.rz);
            this.renderAxes(ctx, Icons.ORBIT, this.rotation, x, drawY, w);
            drawY += rowStep;
        }

        this.renderButtons(ctx, x, drawY, w);

        if (this.light.isDirectional())
        {
            String direction = String.format(
                Locale.ROOT,
                UIKeys.PROP_DIRECTION.get(),
                String.format(Locale.ROOT, "%.2f", this.light.dx),
                String.format(Locale.ROOT, "%.2f", this.light.dy),
                String.format(Locale.ROOT, "%.2f", this.light.dz)
            );

            ctx.batcher.text(direction, x + 10, drawY + rowStep + 4, UITheme.TEXT_MUTED);
        }

        ctx.batcher.unclip();

        return currentY + animH;
    }

    /** Drawn after the whole inspector, as it covers the sections below. */
    public void renderMenu(UIContext ctx)
    {
        this.menu.render(ctx);
    }

    public boolean menuClicked(int mx, int my)
    {
        return this.menu.mouseClicked(mx, my);
    }

    /** End of the inspector, for the menu to stay inside. */
    public void setBottom(int bottom)
    {
        this.bottom = bottom;
    }

    @Override
    public boolean mouseClicked(int mx, int my, int relativeMy, int btn, int x, int currentY, int w)
    {
        boolean inside = mx >= x && mx < x + w && relativeMy >= currentY && relativeMy < currentY + this.getOccupiedHeight();

        if (inside && btn == BUTTON_RIGHT)
        {
            this.menu.open(mx, my, x + 2, x + w - 2, this.bottom);

            return true;
        }

        if (InspectorUiHelper.isHeaderHit(mx, relativeMy, x, currentY, w))
        {
            this.expanded = !this.expanded;

            return true;
        }

        if (!inside || !this.expanded)
        {
            return false;
        }

        for (int i = 0; i < 3; i++)
        {
            if (this.position[i].mouseClicked(mx, my, btn) || this.light.isDirectional() && this.rotation[i].mouseClicked(mx, my, btn))
            {
                return true;
            }
        }

        int rowStep = InspectorUiHelper.ELEMENT_H + InspectorUiHelper.GAP;
        int buttonsY = currentY + InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP + rowStep * (this.light.isDirectional() ? 2 : 1);

        if (!InspectorUiHelper.isRowButtonHit(mx, relativeMy, x, buttonsY, w))
        {
            return false;
        }

        int button = this.buttonAt(mx, x, w);

        if (button == 0)
        {
            this.placeAtCamera();
        }
        else if (button == 1)
        {
            this.aimAlongCameraLook();
        }
        else if (button == 2)
        {
            this.menu.open(mx, my, x + 2, x + w - 2, this.bottom);
        }

        return true;
    }

    private void renderAxes(UIContext ctx, Icon icon, UITrackpad[] trackpads, int x, int y, int w)
    {
        int startX = x + 10 + ICON_W;
        int columnW = (w - 20 - ICON_W - 4) / 3;

        ctx.batcher.icon(icon, x + 10, y, UITheme.TEXT_SECONDARY);

        for (int i = 0; i < trackpads.length; i++)
        {
            trackpads[i].resize(startX + (columnW + 2) * i, y, columnW, InspectorUiHelper.ELEMENT_H);
            trackpads[i].render(ctx);
        }
    }

    private void renderButtons(UIContext ctx, int x, int y, int w)
    {
        int hovered = InspectorUiHelper.isRowButtonHit(ctx.mouseX, ctx.mouseY, x, y, w) ? this.buttonAt(ctx.mouseX, x, w) : -1;
        int buttonW = this.textButtonWidth(w);

        this.renderButton(ctx, x + 10, y, buttonW, UIKeys.PROP_PLACE_HERE.get(), hovered == 0);

        if (this.light.isDirectional())
        {
            this.renderButton(ctx, x + 12 + buttonW, y, buttonW, UIKeys.PROP_AIM_LOOK.get(), hovered == 1);
        }

        UITheme.drawIconButton(ctx, x + w - 10 - ICON_W, y, ICON_W, InspectorUiHelper.ELEMENT_H, Icons.MORE, UITheme.TEXT_PRIMARY, false, hovered == 2);
    }

    private void renderButton(UIContext ctx, int x, int y, int w, String label, boolean hovered)
    {
        String text = UITheme.trimToWidth(label, w - 4);

        UITheme.drawSurfaceButton(ctx, x, y, w, InspectorUiHelper.ELEMENT_H, UITheme.ACCENT_PRIMARY, false, hovered);
        ctx.batcher.text(text, x + (w - CalPlatform.textWidth(text)) / 2, y + 4, hovered ? UITheme.TEXT_ACTIVE : UITheme.TEXT_PRIMARY);
    }

    /** 0 places the light, 1 aims it and 2 opens the menu; -1 is between them. */
    private int buttonAt(int mx, int x, int w)
    {
        if (mx >= x + w - 10 - ICON_W)
        {
            return 2;
        }

        int buttonW = this.textButtonWidth(w);
        int offset = mx - x - 10;
        int button = offset / (buttonW + 2);

        return offset >= 0 && offset % (buttonW + 2) < buttonW && button < (this.light.isDirectional() ? 2 : 1) ? button : -1;
    }

    private int textButtonWidth(int w)
    {
        int space = w - 20 - ICON_W - 2;

        return this.light.isDirectional() ? (space - 2) / 2 : space;
    }

    private void placeAtCamera()
    {
        MinecraftClient mc = MinecraftClient.getInstance();

        if (mc.player != null)
        {
            UndoManager.pushState();
            this.light.x = mc.player.getX();
            this.light.y = mc.player.getEyeY();
            this.light.z = mc.player.getZ();
            this.onUpdate.run();
        }
    }

    private void aimAlongCameraLook()
    {
        MinecraftClient mc = MinecraftClient.getInstance();

        if (mc.player != null)
        {
            UndoManager.pushState();

            Vec3d look = mc.player.getRotationVector();

            this.light.dx = (float) look.x;
            this.light.dy = (float) look.y;
            this.light.dz = (float) look.z;
            LightOrientationMath.updateEulerFromDirection(this.light, true, true, true);
            this.onUpdate.run();
        }
    }

    private void rotated()
    {
        LightOrientationMath.applyEulerToSpotDirection(this.light);
        this.onUpdate.run();
    }
}
