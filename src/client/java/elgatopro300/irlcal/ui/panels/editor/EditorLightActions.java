package elgatopro300.irlcal.ui.panels.editor;

import elgatopro300.irlcal.bbs.platform.RenderApi;
import elgatopro300.irlcal.gizmo.LightGizmo;
import elgatopro300.irlcal.manager.LightDtoMapper;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.LightInstanceDto;
import elgatopro300.irlcal.manager.LightKind;
import elgatopro300.irlcal.manager.LightManager;
import elgatopro300.irlcal.manager.LightSaveManager;
import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.platform.CalInputKeys;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import net.minecraft.util.math.Vec3d;

import java.util.concurrent.ThreadLocalRandom;

/**
 * What the editor does with whole lights, for its buttons, menus and keys to share: create,
 * copy, duplicate and delete. Each one can be undone and leaves the right light selected.
 */
public final class EditorLightActions
{
    /** New lights appear this far in front of the camera, so they are in view with their gizmo. */
    private static final double NEW_LIGHT_DISTANCE = 4D;

    private EditorLightActions()
    {}

    public static void createInFront(LightKind kind)
    {
        Vec3d look = LightGizmo.INSTANCE.getViewDirection();

        create(kind, RenderApi.cameraPosition(RenderApi.camera()).add(look.multiply(NEW_LIGHT_DISTANCE)));
    }

    public static void create(LightKind kind, Vec3d pos)
    {
        UndoManager.pushState();

        int id = newId();
        LightInstance light = kind == LightKind.POINT
            ? LightManager.INSTANCE.updatePoint(id, pos.x, pos.y, pos.z, 1F, 1F, 1F, 1F, 6F)
            : LightManager.INSTANCE.updateSpot(id, pos.x, pos.y, pos.z, 0F, -1F, 0F, 1F, 1F, 1F, 1F, 35F, 10F, 12F);

        if (kind == LightKind.AREA)
        {
            LightManager.INSTANCE.convertLightType(id, kind);
        }

        light.persistent = true;
        LightGizmo.INSTANCE.setSelectedLight(light);
    }

    public static void delete(LightInstance light)
    {
        if (light == null)
        {
            return;
        }

        UndoManager.pushState();
        LightManager.INSTANCE.remove(light.id);

        if (LightGizmo.INSTANCE.getSelectedLight() == light)
        {
            LightGizmo.INSTANCE.setSelectedLight(null);
        }
    }

    public static void duplicate(LightInstance light)
    {
        if (light != null)
        {
            paste(new LightInstanceDto(light));
        }
    }

    public static void save()
    {
        LightSaveManager.forceSaveCurrent();
        RenderApi.chat(UIKeys.SAVED_SUCCESS.get());
    }

    public static boolean keyPressed(EditorSessionState session, boolean ctrl, int keyCode)
    {
        LightInstance selected = LightGizmo.INSTANCE.getSelectedLight();

        if (ctrl && keyCode == CalInputKeys.KEY_S)
        {
            save();

            return true;
        }

        if (ctrl && keyCode == CalInputKeys.KEY_C && selected != null)
        {
            session.copiedLight = new LightInstanceDto(selected);

            return true;
        }

        if (ctrl && keyCode == CalInputKeys.KEY_V && session.copiedLight != null)
        {
            paste(session.copiedLight);

            return true;
        }

        if (keyCode == CalInputKeys.KEY_DELETE && selected != null)
        {
            delete(selected);

            return true;
        }

        return false;
    }

    private static void paste(LightInstanceDto template)
    {
        UndoManager.pushState();

        LightInstance light = LightDtoMapper.duplicateIntoManager(
            LightManager.INSTANCE,
            template,
            newId(),
            template.x + 1D,
            template.y,
            template.z + 1D,
            (template.name == null ? "" : template.name) + " (Copy)"
        );

        LightGizmo.INSTANCE.setSelectedLight(light);
    }

    private static int newId()
    {
        return ThreadLocalRandom.current().nextInt(100000, 999999);
    }
}
