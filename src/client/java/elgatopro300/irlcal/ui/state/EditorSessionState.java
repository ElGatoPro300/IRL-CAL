package elgatopro300.irlcal.ui.state;

import elgatopro300.irlcal.manager.LightInstanceDto;
import elgatopro300.irlcal.manager.LightTransform;
import elgatopro300.irlcal.ui.EditorSettings;
import elgatopro300.irlcal.ui.dock.EditorFrame;
import elgatopro300.irlcal.ui.dock.EditorLayout;
import elgatopro300.irlcal.ui.dock.EditorTab;
import elgatopro300.irlcal.ui.elements.popup.PopupHost;
import elgatopro300.irlcal.ui.elements.trackpad.TrackpadFocus;
import elgatopro300.irlcal.ui.panels.timeline.TimelineView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Scoped mutable editor session state shared between editor screen, panel, and collaborators.
 * Replaces legacy static mutable fields on {@code UIEditorPanel}.
 */
public class EditorSessionState
{
    public final List<Integer> currentlyPressedKeys = new ArrayList<>();

    /** The held keys that a shortcut of the editor used, which do not move the camera. */
    private final Set<Integer> shortcutKeys = new HashSet<>();

    public final TrackpadFocus trackpads = new TrackpadFocus(this::isKeyPressed);
    public final EditorLayout layout = new EditorLayout();
    public final EditorFrame frame = new EditorFrame();
    public final TimelineView timeline = new TimelineView();
    public final PopupHost popups = new PopupHost();

    public LightInstanceDto copiedLight;
    public LightTransform copiedTransform;
    public EditorTab tab = EditorTab.LIGHTS;
    /** Dragging the view turns the camera around the selected light instead of around itself. */
    public boolean orbitCamera = true;
    public int activeRebindingKeyIndex = -1;
    public int cameraSpeedIndex = 20;
    public double lastScrollX;
    public double lastScrollY = 1D;

    public void loadLayout()
    {
        this.layout.deserialize(EditorSettings.INSTANCE.dockLayoutJson);
    }

    public void saveLayout()
    {
        EditorSettings.INSTANCE.dockLayoutJson = this.layout.serialize();
        EditorSettings.INSTANCE.save();
    }

    /**
     * Computes camera flight speed multiplier from the discrete speed index.
     */
    public double getCameraSpeed()
    {
        if (this.cameraSpeedIndex <= 10)
        {
            return this.cameraSpeedIndex / 100D;
        }
        else if (this.cameraSpeedIndex <= 20)
        {
            return (this.cameraSpeedIndex - 10) / 10D;
        }
        else if (this.cameraSpeedIndex <= 30)
        {
            return (this.cameraSpeedIndex - 20) / 1D;
        }

        return (this.cameraSpeedIndex - 30) * 10D;
    }

    /**
     * Records a pressed key if not already tracked.
     */
    public void addPressedKey(int keyCode)
    {
        if (!this.currentlyPressedKeys.contains(keyCode))
        {
            this.currentlyPressedKeys.add(keyCode);
        }
    }

    /**
     * Removes a released key from the active key list.
     */
    public void removePressedKey(int keyCode)
    {
        this.currentlyPressedKeys.remove(Integer.valueOf(keyCode));
        this.shortcutKeys.remove(keyCode);
    }

    /** Keeps a held key for the shortcut that used it, until it is released. */
    public void takeForShortcut(int keyCode)
    {
        this.shortcutKeys.add(keyCode);
    }

    public boolean isTakenByShortcut(int keyCode)
    {
        return this.shortcutKeys.contains(keyCode);
    }

    /**
     * Checks whether a key is currently held down.
     */
    public boolean isKeyPressed(int keyCode)
    {
        return this.currentlyPressedKeys.contains(keyCode);
    }

    /**
     * Clears tracked pressed keys (e.g., when closing the editor screen).
     */
    public void clearPressedKeys()
    {
        this.currentlyPressedKeys.clear();
        this.shortcutKeys.clear();
    }
}
