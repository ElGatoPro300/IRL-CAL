package elgatopro300.irlcal.ui.panels.editor;

import elgatopro300.irlcal.bbs.platform.RenderApi;
import elgatopro300.irlcal.gizmo.LightGizmo;
import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.LightKind;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.dock.EditorFrame;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Handles right-click viewport raycasting and context menu actions (add/delete light).
 */
public class ViewportContextMenu
{
    private static final int POPUP_WIDTH = 120;
    private static final int ITEM_HEIGHT = 18;

    private boolean visible;
    private int popupX;
    private int popupY;
    private Vec3d worldPos;
    private boolean clickingLight;

    public boolean isVisible()
    {
        return this.visible;
    }

    public void render(UIContext ctx, int screenW, int screenH)
    {
        if (!this.visible)
        {
            return;
        }

        int popH = ITEM_HEIGHT * (this.clickingLight ? 1 : LightKind.values().length);
        int popX = this.clampX(this.popupX, screenW);
        int popY = this.clampY(this.popupY, popH, screenH);

        UITheme.drawContextMenuPanel(ctx, popX, popY, POPUP_WIDTH, popH);

        if (this.clickingLight)
        {
            this.renderItem(ctx, popX, popY, Icons.TRASH, UIKeys.DELETE_LIGHT.get(), UITheme.ACCENT_RED);

            return;
        }

        for (LightKind kind : LightKind.values())
        {
            this.renderItem(ctx, popX, popY + kind.ordinal() * ITEM_HEIGHT, kind == LightKind.POINT ? Icons.LIGHT : Icons.FRUSTUM, addLabel(kind), UITheme.primaryColor());
        }
    }

    private void renderItem(UIContext ctx, int x, int y, Icon icon, String label, int accent)
    {
        boolean hover = ctx.mouseX >= x && ctx.mouseX < x + POPUP_WIDTH && ctx.mouseY >= y && ctx.mouseY < y + ITEM_HEIGHT;

        if (hover)
        {
            ctx.batcher.box(x + 1, y + 1, x + POPUP_WIDTH - 1, y + ITEM_HEIGHT - 1, UITheme.isSurfaceBlur() ? 0x38000000 : UITheme.surfaceLight());
            ctx.batcher.box(x + 1, y + 2, x + 3, y + ITEM_HEIGHT - 2, accent);
        }

        ctx.batcher.icon(icon, x + 4, y + 1, hover ? UITheme.TEXT_ACTIVE : accent);
        ctx.batcher.text(UITheme.trimToWidth(label, POPUP_WIDTH - 26), x + 22, y + 5, hover ? UITheme.TEXT_ACTIVE : UITheme.TEXT_PRIMARY);
    }

    private static String addLabel(LightKind kind)
    {
        return (switch (kind)
        {
            case POINT -> UIKeys.ADD_POINT;
            case SPOT -> UIKeys.ADD_SPOT;
            case AREA -> UIKeys.ADD_AREA;
        }).get();
    }

    public boolean handlePopupClick(int mx, int my, int screenW, int screenH)
    {
        if (!this.visible)
        {
            return false;
        }

        int popH = ITEM_HEIGHT * (this.clickingLight ? 1 : LightKind.values().length);
        int popX = this.clampX(this.popupX, screenW);
        int popY = this.clampY(this.popupY, popH, screenH);

        if (mx >= popX && mx < popX + POPUP_WIDTH && my >= popY && my < popY + popH)
        {
            int clickedIdx = (my - popY) / ITEM_HEIGHT;

            this.executeAction(clickedIdx);
            this.close();
            return true;
        }

        this.close();
        return false;
    }

    /** Opens it for what is in the world under a point of the view. */
    public boolean tryOpen(int mx, int my, EditorFrame frame)
    {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null)
        {
            return false;
        }

        Vec3d rayDir = LightGizmo.INSTANCE.getRayDirection(frame.toWindowX(mx), frame.toWindowY(my));
        Camera camera = RenderApi.camera();
        Vec3d rayStart = RenderApi.cameraPosition(camera);
        LightInstance clickedLight = LightGizmo.INSTANCE.checkBillboardClickExternal(rayStart, rayDir);

        if (clickedLight != null)
        {
            LightGizmo.INSTANCE.setSelectedLight(clickedLight);
            this.clickingLight = true;
            this.worldPos = new Vec3d(clickedLight.x, clickedLight.y, clickedLight.z);
        }
        else
        {
            this.clickingLight = false;
            Vec3d rayEnd = rayStart.add(rayDir.multiply(100D));
            BlockHitResult hit = client.world.raycast(new RaycastContext(
                rayStart,
                rayEnd,
                RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE,
                client.player
            ));

            if (hit != null && hit.getType() == HitResult.Type.BLOCK)
            {
                this.worldPos = hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(0.2D));
            }
            else
            {
                this.worldPos = rayStart.add(rayDir.multiply(8D));
            }
        }

        this.visible = true;
        this.popupX = mx;
        this.popupY = my;
        return true;
    }

    private void executeAction(int clickedIdx)
    {
        if (this.clickingLight)
        {
            EditorLightActions.delete(LightGizmo.INSTANCE.getSelectedLight());
        }
        else if (this.worldPos != null && clickedIdx < LightKind.values().length)
        {
            EditorLightActions.create(LightKind.values()[clickedIdx], this.worldPos);
        }
    }

    public void close()
    {
        this.visible = false;
        this.clickingLight = false;
    }

    private int clampX(int x, int screenW)
    {
        return x + POPUP_WIDTH > screenW ? screenW - POPUP_WIDTH - 4 : x;
    }

    private int clampY(int y, int popH, int screenH)
    {
        return y + popH > screenH ? screenH - popH - 4 : y;
    }
}
