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

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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
        Minecraft client = Minecraft.getInstance();

        if (client.level == null)
        {
            return null;
        }

        Vec3 direction = LightGizmo.INSTANCE.getRayDirection(frame.toWindowX(mx), frame.toWindowY(my));
        Vec3 start = RenderApi.cameraPosition(RenderApi.camera());
        LightInstance light = LightGizmo.INSTANCE.checkBillboardClickExternal(start, direction);
        List<PopupAction> actions = new ArrayList<>();

        if (light != null)
        {
            LightGizmo.INSTANCE.setSelectedLight(light);
            actions.add(new PopupAction(Icons.TRASH, UIKeys.DELETE_LIGHT.get(), UITheme.ACCENT_RED, () -> EditorLightActions.delete(light)));
        }
        else
        {
            Vec3 place = findPlace(client, start, direction);

            for (LightKind kind : LightKind.values())
            {
                actions.add(new PopupAction(kind == LightKind.POINT ? Icons.LIGHT : Icons.FRUSTUM, addLabel(kind), () -> EditorLightActions.create(kind, place)));
            }
        }

        return new UIPopupMenu(actions, mx, my, frame.windowW, frame.windowH);
    }

    /** Next to the block under the cursor, or in the air. */
    private static Vec3 findPlace(Minecraft client, Vec3 start, Vec3 direction)
    {
        BlockHitResult hit = client.level.clip(new ClipContext(
            start,
            start.add(direction.scale(REACH)),
            ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE,
            client.player
        ));

        if (hit != null && hit.getType() == HitResult.Type.BLOCK)
        {
            return hit.getLocation().add(new Vec3(hit.getDirection().getStepX(), hit.getDirection().getStepY(), hit.getDirection().getStepZ()).scale(0.2D));
        }

        return start.add(direction.scale(AIR_DISTANCE));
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
