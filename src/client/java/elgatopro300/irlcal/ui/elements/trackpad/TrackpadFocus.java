package elgatopro300.irlcal.ui.elements.trackpad;

import elgatopro300.irlcal.platform.CalInputKeys;
import elgatopro300.irlcal.ui.elements.UITrackpad;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * Trackpad of an editor that is being typed in or dragged. While there is one it gets the mouse and the keys
 * before anything else, wherever the cursor is.
 */
public final class TrackpadFocus
{
    private static final double MIN_SPEED = 1D / 16D;
    private static final double MAX_SPEED = 16D;

    private final IntPredicate pressedKeys;
    private final List<UITrackpad> visible = new ArrayList<>();
    private UITrackpad editing;
    private UITrackpad dragging;
    private boolean releasePending;
    private double speed = 1D;

    /**
     * @param pressedKeys tells whether a key is being held
     */
    public TrackpadFocus(IntPredicate pressedKeys)
    {
        this.pressedKeys = pressedKeys;
    }

    /**
     * Called before drawing the screen: Tab goes through the trackpads in the order they are drawn, and one that is
     * not drawn any more, as when its section was closed, does not keep the keys.
     */
    public void beginFrame()
    {
        if (this.isActive() && !this.visible.contains(this.editing != null ? this.editing : this.dragging))
        {
            this.clear();
        }

        this.visible.clear();
    }

    public void addVisible(UITrackpad trackpad)
    {
        this.visible.add(trackpad);
    }

    public boolean isActive()
    {
        return this.editing != null || this.dragging != null;
    }

    public boolean isEditing(UITrackpad trackpad)
    {
        return this.editing == trackpad;
    }

    public boolean isDragging(UITrackpad trackpad)
    {
        return this.dragging == trackpad;
    }

    public void edit(UITrackpad trackpad)
    {
        if (this.editing != trackpad)
        {
            this.commit();
            this.editing = trackpad;
        }
    }

    public void stopEditing()
    {
        this.editing = null;
    }

    public void startDragging(UITrackpad trackpad)
    {
        this.commit();
        this.dragging = trackpad;
    }

    /** Applies what was typed. */
    public void commit()
    {
        if (this.editing != null)
        {
            this.editing.commitEdit();
        }
    }

    /** Forgets the trackpad without applying anything, as when its panel is made again. */
    public void clear()
    {
        this.releasePending |= this.dragging != null;
        this.editing = null;
        this.dragging = null;
    }

    public boolean isSnapping()
    {
        return this.isDown(CalInputKeys.KEY_LEFT_CONTROL, CalInputKeys.KEY_RIGHT_CONTROL);
    }

    /** How much faster than usual a value changes with the keys that are held. */
    public double getFactor()
    {
        if (this.isDown(CalInputKeys.KEY_LEFT_SHIFT, CalInputKeys.KEY_RIGHT_SHIFT))
        {
            return TrackpadScale.MODIFIER;
        }

        return this.isDown(CalInputKeys.KEY_LEFT_ALT, CalInputKeys.KEY_RIGHT_ALT) ? 1D / TrackpadScale.MODIFIER : 1D;
    }

    public double getDragFactor()
    {
        return this.getFactor() * this.speed;
    }

    public double getSpeed()
    {
        return this.speed;
    }

    public boolean mouseClicked(int mx, int my, int btn)
    {
        if (this.dragging != null)
        {
            if (btn == 1)
            {
                this.cancelDrag();
            }

            return true;
        }

        if (this.editing != null && !this.editing.isHovered(mx, my))
        {
            this.commit();
        }

        return false;
    }

    public boolean mouseDragged(double mx, int btn)
    {
        if (this.dragging != null)
        {
            this.dragging.dragTo(mx);

            return true;
        }

        return this.releasePending && btn == 0;
    }

    public boolean mouseReleased(int btn)
    {
        if (btn != 0)
        {
            return this.dragging != null;
        }

        if (this.dragging != null)
        {
            UITrackpad released = this.dragging;

            this.dragging = null;
            released.endDrag();

            return true;
        }

        boolean pending = this.releasePending;

        this.releasePending = false;

        return pending;
    }

    /** The wheel makes a drag faster or slower. */
    public boolean scroll(double amount)
    {
        if (this.dragging == null)
        {
            return false;
        }

        this.speed = Math.max(MIN_SPEED, Math.min(MAX_SPEED, amount > 0D ? this.speed * 2D : this.speed / 2D));

        return true;
    }

    public boolean keyPressed(int key)
    {
        if (this.dragging != null)
        {
            if (key == CalInputKeys.KEY_ESCAPE)
            {
                this.cancelDrag();
            }

            return true;
        }

        if (this.editing == null)
        {
            return false;
        }

        if (key == CalInputKeys.KEY_TAB)
        {
            this.editNext(this.isDown(CalInputKeys.KEY_LEFT_SHIFT, CalInputKeys.KEY_RIGHT_SHIFT) ? -1 : 1);
        }
        else
        {
            this.editing.typeKey(key);
        }

        return true;
    }

    public boolean charTyped(char character)
    {
        if (this.editing != null)
        {
            this.editing.typeCharacter(character);
        }

        return this.isActive();
    }

    private void cancelDrag()
    {
        UITrackpad cancelled = this.dragging;

        this.clear();
        cancelled.cancelDrag();
    }

    private void editNext(int offset)
    {
        int index = this.visible.indexOf(this.editing);

        this.commit();

        if (index >= 0)
        {
            this.visible.get(Math.floorMod(index + offset, this.visible.size())).startEditing();
        }
    }

    private boolean isDown(int left, int right)
    {
        return this.pressedKeys.test(left) || this.pressedKeys.test(right);
    }
}
