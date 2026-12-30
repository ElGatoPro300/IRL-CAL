package elgatopro300.irlcal.ui.panels.editor;

import elgatopro300.irlcal.bbs.platform.RenderApi;
import elgatopro300.irlcal.gizmo.LightGizmo;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.LightKind;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.dock.EditorFrame;
import elgatopro300.irlcal.ui.elements.popup.PopupAction;
import elgatopro300.irlcal.ui.elements.popup.UIPopupMenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.List;

/** Menu of the right button on the view: what can be done with the light or the place under the cursor. */
public final class ViewportContextMenu
{
    private static final double REACH = 100D;
    private static final double AIR_DISTANCE = 8D;

    private ViewportContextMenu()
    {
    }

    /** Selects the light under the cursor, if there is one. Null when there is no world. */
    public static UIPopupMenu create(int mx, int my, EditorFrame frame)
    {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null)
        {
            return null;
        }

        Vec3d direction = LightGizmo.INSTANCE.getRayDirection(frame.toWindowX(mx), frame.toWindowY(my));
        Vec3d start = RenderApi.cameraPosition(RenderApi.camera());
        LightInstance light = LightGizmo.INSTANCE.checkBillboardClickExternal(start, direction);
        List<PopupAction> actions = new ArrayList<>();

        if (light != null)
        {
            LightGizmo.INSTANCE.setSelectedLight(light);
            actions.add(new PopupAction(Icons.TRASH, UIKeys.DELETE_LIGHT.get(), UITheme.ACCENT_RED, () -> EditorLightActions.delete(light)));
        }
        else
        {
            Vec3d place = findPlace(client, start, direction);

            for (LightKind kind : LightKind.values())
            {
                actions.add(new PopupAction(kind == LightKind.POINT ? Icons.LIGHT : Icons.FRUSTUM, addLabel(kind), () -> EditorLightActions.create(kind, place)));
            }
        }

        return new UIPopupMenu(actions, mx, my, frame.windowW, frame.windowH);
    }

    /** Next to the block under the cursor, or in the air. */
    private static Vec3d findPlace(MinecraftClient client, Vec3d start, Vec3d direction)
    {
        BlockHitResult hit = client.world.raycast(new RaycastContext(
            start,
            start.add(direction.multiply(REACH)),
            RaycastContext.ShapeType.OUTLINE,
            RaycastContext.FluidHandling.NONE,
            client.player
        ));

        if (hit != null && hit.getType() == HitResult.Type.BLOCK)
        {
            return hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(0.2D));
        }

        return start.add(direction.multiply(AIR_DISTANCE));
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
}
