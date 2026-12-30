package elgatopro300.irlcal.manager;

import elgatopro300.irlcal.CALLights;
import elgatopro300.irlcal.animation.LightAnimation;
import elgatopro300.irlcal.gizmo.LightGizmo;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure snapshot-based undo/redo history manager for persistent lights.
 */
public class UndoManager
{
    private static final Gson GSON = new Gson();
    private static final Type STATE_TYPE = new TypeToken<CALUndoState>() {}.getType();
    private static final int MAX_HISTORY = 50;

    private static final List<String> UNDO_STACK = new ArrayList<>();
    private static final List<String> REDO_STACK = new ArrayList<>();
    private static Runnable restoreListener;

    public static void setRestoreListener(Runnable listener)
    {
        restoreListener = listener;
    }

    public static void pushState()
    {
        try
        {
            UNDO_STACK.add(captureSnapshotJson());

            if (UNDO_STACK.size() > MAX_HISTORY)
            {
                UNDO_STACK.remove(0);
            }

            REDO_STACK.clear();
        }
        catch (Exception e)
        {
            CALLights.LOGGER.error("Failed to push undo state", e);
        }
    }

    /**
     * Forgets the last pushed state, when the change it was for has been cancelled.
     */
    public static void dropState()
    {
        if (!UNDO_STACK.isEmpty())
        {
            UNDO_STACK.remove(UNDO_STACK.size() - 1);
        }
    }

    public static void undo()
    {
        if (UNDO_STACK.isEmpty())
        {
            return;
        }

        try
        {
            REDO_STACK.add(captureSnapshotJson());

            String json = UNDO_STACK.remove(UNDO_STACK.size() - 1);

            restoreState(json);
        }
        catch (Exception e)
        {
            CALLights.LOGGER.error("Failed to undo state", e);
        }
    }

    public static void redo()
    {
        if (REDO_STACK.isEmpty())
        {
            return;
        }

        try
        {
            UNDO_STACK.add(captureSnapshotJson());

            String json = REDO_STACK.remove(REDO_STACK.size() - 1);

            restoreState(json);
        }
        catch (Exception e)
        {
            CALLights.LOGGER.error("Failed to redo state", e);
        }
    }

    private static String captureSnapshotJson()
    {
        List<LightInstanceDto> dtos = LightDtoMapper.collectPersistentDtos(LightManager.INSTANCE);
        LightInstance selected = LightGizmo.INSTANCE.getSelectedLight();
        int selectedId = selected != null ? selected.id : -1;

        return GSON.toJson(new CALUndoState(selectedId, dtos));
    }

    private static void restoreState(String json)
    {
        Map<Integer, LightAnimation> animations = new HashMap<>();

        for (LightKind kind : LightKind.values())
        {
            for (LightInstance light : LightManager.INSTANCE.getLights(kind))
            {
                if (light.animation != null)
                {
                    animations.put(light.id, light.animation);
                }
            }
        }

        LightManager.INSTANCE.clear();

        CALUndoState state = GSON.fromJson(json, STATE_TYPE);

        if (state != null && state.lights != null)
        {
            for (LightInstanceDto dto : state.lights)
            {
                LightDtoMapper.applyToManager(LightManager.INSTANCE, dto, false);
            }

            animations.forEach((id, animation) ->
            {
                LightInstance light = LightManager.INSTANCE.findById(id);

                if (light != null && light.animation != null)
                {
                    light.animation.continueFrom(animation);
                }
            });

            LightInstance selected = LightManager.INSTANCE.findById(state.selectedLightId);

            LightGizmo.INSTANCE.setSelectedLight(selected);
        }

        if (restoreListener != null)
        {
            restoreListener.run();
        }
    }

    public static class CALUndoState
    {
        public int selectedLightId;
        public List<LightInstanceDto> lights;

        public CALUndoState(int selectedLightId, List<LightInstanceDto> lights)
        {
            this.selectedLightId = selectedLightId;
            this.lights = lights;
        }
    }
}
