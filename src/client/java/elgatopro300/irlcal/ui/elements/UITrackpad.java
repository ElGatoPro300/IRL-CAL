package elgatopro300.irlcal.ui.elements;

import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.platform.CalInputKeys;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIElement;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.trackpad.TrackpadEditor;
import elgatopro300.irlcal.ui.elements.trackpad.TrackpadFocus;
import elgatopro300.irlcal.ui.elements.trackpad.TrackpadLayout;
import elgatopro300.irlcal.ui.elements.trackpad.TrackpadRenderer;
import elgatopro300.irlcal.ui.elements.trackpad.TrackpadScale;

import java.util.function.Consumer;

/**
 * Number field with the controls of the trackpads of BBS CML: drag it (Shift faster, Alt slower, Ctrl by steps,
 * the wheel changes the speed, right click or Escape cancels), click it to type a number or a sum, Ctrl + click
 * rounds it and the middle button changes its sign.
 */
public class UITrackpad extends UIElement
{
    private static final int BUTTON_LEFT = 0;
    private static final int BUTTON_MIDDLE = 2;
    private static final int DEAD_ZONE = 3;
    private static final int SCREEN_BORDER = 5;
    private static final int WRAP_PADDING = 10;

    private final TrackpadScale scale;
    private final TrackpadRenderer renderer = new TrackpadRenderer();
    /** The one of the editor, taken from the context when drawn. */
    private TrackpadFocus focus = new TrackpadFocus((key) -> false);
    private TrackpadEditor editor;
    private Consumer<Float> onChange;
    private IKey labelKey;
    private String rawLabel;
    private float value;
    private boolean undo = true;

    private double pressX;
    private double lastX;
    private double dragValue;
    private float valueBeforeDrag;
    private boolean moved;
    private boolean wrapped;
    private boolean changedByDrag;

    public UITrackpad(IKey labelKey, float initial, float min, float max, Consumer<Float> onChange)
    {
        this.scale = new TrackpadScale(min, max);
        this.labelKey = labelKey;
        this.value = initial;
        this.onChange = onChange;
    }

    public UITrackpad(String label, float initial, float min, float max, Consumer<Float> onChange)
    {
        this.scale = new TrackpadScale(min, max);
        this.rawLabel = label;
        this.value = initial;
        this.onChange = onChange;
        this.useAxisSteps();
    }

    public String getLabel()
    {
        return this.labelKey != null ? this.labelKey.get() : (this.rawLabel != null ? this.rawLabel : "");
    }

    public void updateConfig(IKey labelKey, float min, float max)
    {
        this.labelKey = labelKey;
        this.rawLabel = null;
        this.scale.setLimits(min, max);
    }

    public void updateConfig(String label, float min, float max)
    {
        this.rawLabel = label;
        this.labelKey = null;
        this.scale.setLimits(min, max);
        this.useAxisSteps();
    }

    public void setOnChange(Consumer<Float> onChange)
    {
        this.onChange = onChange;
    }

    public UITrackpad setArrowStep(float step)
    {
        this.scale.setIncrement(step);

        return this;
    }

    /** For a time: whole ticks, or seconds. */
    public UITrackpad setTimeSteps(boolean ticks)
    {
        this.scale.setSteps(ticks ? 0.25D : 0.01D, ticks ? 1D : 0.1D);
        this.scale.setWhole(ticks);

        return this;
    }

    /** For the values that are not of a light, as the undo history only has the lights. */
    public UITrackpad disableUndo()
    {
        this.undo = false;

        return this;
    }

    public void setValue(float value)
    {
        this.value = (float) this.scale.clamp(value);
    }

    public float getValue()
    {
        return this.value;
    }

    @Override
    public void render(UIContext ctx)
    {
        this.focus = ctx.trackpads;
        this.focus.addVisible(this);

        boolean dragging = this.focus.isDragging(this);
        String number = TrackpadScale.format(this.value);

        if (dragging && this.focus.getSpeed() != 1D)
        {
            number += " (x" + TrackpadScale.format(this.focus.getSpeed()) + ")";
        }

        this.renderer.render(ctx, this.layout(), new TrackpadRenderer.TrackpadView(
            this.getLabel(),
            number,
            this.textColor(),
            this.scale.fill(this.value),
            dragging,
            this.focus.isEditing(this) ? this.editor : null
        ));
    }

    @Override
    public boolean mouseClicked(int mx, int my, int btn)
    {
        TrackpadLayout layout = this.layout();

        if (!this.isHovered(mx, my))
        {
            return false;
        }

        if (btn == BUTTON_MIDDLE)
        {
            this.focus.commit();
            this.change(this.scale.clamp(-this.value));

            return true;
        }

        if (btn != BUTTON_LEFT)
        {
            return false;
        }

        if (layout.isLess(mx, my) || layout.isMore(mx, my))
        {
            this.focus.commit();
            this.change(this.scale.step(this.value, layout.isMore(mx, my) ? 1D : -1D, this.focus.getFactor()));
        }
        else if (this.focus.isEditing(this))
        {
            this.editor.selectAll();
        }
        else if (this.focus.isSnapping())
        {
            this.focus.commit();
            this.change(this.scale.clamp(Math.rint(this.value)));
        }
        else
        {
            this.focus.startDragging(this);
            this.pressX = mx;
            this.lastX = mx;
            this.dragValue = this.value;
            this.valueBeforeDrag = this.value;
            this.moved = false;
            this.wrapped = false;
            this.changedByDrag = false;
        }

        return true;
    }

    /** Follows the cursor to {@code mx}; at a side of the screen the cursor goes on from the other one. */
    public void dragTo(double mx)
    {
        if (!this.moved)
        {
            if (Math.abs(mx - this.pressX) < DEAD_ZONE)
            {
                return;
            }

            this.moved = true;
            this.lastX = mx;
        }

        int width = CalPlatform.scaledWidth();
        double pixels = mx - this.lastX;

        /* An event from before the cursor was moved to the other side */
        if (this.wrapped && Math.abs(pixels) > width / 2D)
        {
            return;
        }

        this.wrapped = false;
        this.lastX = mx;
        this.dragValue = this.scale.drag(this.dragValue, pixels, this.focus.getDragFactor());

        double target = this.focus.isSnapping() ? this.scale.snap(this.dragValue) : this.scale.clamp(this.dragValue);

        if ((float) target != this.value)
        {
            if (!this.changedByDrag)
            {
                this.changedByDrag = true;
                this.pushUndo();
            }

            this.set(target);
        }

        if (mx <= SCREEN_BORDER || mx >= width - SCREEN_BORDER)
        {
            this.wrapped = true;
            this.lastX = mx <= SCREEN_BORDER ? width - WRAP_PADDING : WRAP_PADDING;
            CalPlatform.setCursorPos(this.lastX * CalPlatform.scaleFactor(), CalPlatform.mouseY());
        }
    }

    /** A press that did not move is a click, which starts typing. */
    public void endDrag()
    {
        if (!this.moved)
        {
            this.startEditing();
        }
    }

    public void cancelDrag()
    {
        if (this.changedByDrag)
        {
            this.set(this.valueBeforeDrag);

            if (this.undo)
            {
                UndoManager.dropState();
            }
        }
    }

    public void startEditing()
    {
        this.focus.edit(this);
        this.editor = new TrackpadEditor(TrackpadScale.format(this.value));
    }

    /** Applies the typed number, if there is one. */
    public void commitEdit()
    {
        double typed = this.editor.getResult();

        this.focus.stopEditing();

        if (!Double.isNaN(typed))
        {
            this.change(this.scale.clamp(typed));
        }
    }

    public void typeCharacter(char character)
    {
        this.editor.type(character);
    }

    public void typeKey(int key)
    {
        if (key == CalInputKeys.KEY_ENTER || key == CalInputKeys.KEY_KP_ENTER)
        {
            this.commitEdit();
        }
        else if (key == CalInputKeys.KEY_ESCAPE)
        {
            this.focus.stopEditing();
        }
        else if (key == CalInputKeys.KEY_UP || key == CalInputKeys.KEY_DOWN)
        {
            this.commitEdit();
            this.change(this.scale.step(this.value, key == CalInputKeys.KEY_UP ? 1D : -1D, this.focus.getFactor()));
            this.startEditing();
        }
        else if (key == CalInputKeys.KEY_LEFT || key == CalInputKeys.KEY_RIGHT)
        {
            this.editor.move(key == CalInputKeys.KEY_LEFT ? -1 : 1);
        }
        else if (key == CalInputKeys.KEY_HOME)
        {
            this.editor.moveTo(0);
        }
        else if (key == CalInputKeys.KEY_END)
        {
            this.editor.moveTo(this.editor.getText().length());
        }
        else if (key == CalInputKeys.KEY_BACKSPACE || key == CalInputKeys.KEY_DELETE)
        {
            this.editor.delete(key == CalInputKeys.KEY_BACKSPACE);
        }
        else if (key == CalInputKeys.KEY_A && this.focus.isSnapping())
        {
            this.editor.selectAll();
        }
    }

    private void change(double newValue)
    {
        if ((float) newValue != this.value)
        {
            this.pushUndo();
            this.set(newValue);
        }
    }

    private void set(double newValue)
    {
        this.value = (float) newValue;

        if (this.onChange != null)
        {
            this.onChange.accept(this.value);
        }
    }

    private void pushUndo()
    {
        if (this.undo)
        {
            UndoManager.pushState();
        }
    }

    /** Some raw labels are the axes of a position (X) or of a rotation (RX), which have the steps of BBS CML. */
    private void useAxisSteps()
    {
        if (this.isAxis())
        {
            if (this.rawLabel.length() == 1)
            {
                this.scale.setSteps(1D / 32D, 1D / 16D);
            }
            else
            {
                this.scale.setSteps(1D, 15D);
            }
        }
    }

    private boolean isAxis()
    {
        return this.rawLabel != null && this.rawLabel.matches("R?[XYZ]");
    }

    private int textColor()
    {
        if (!this.isAxis())
        {
            return UITheme.TEXT_PRIMARY;
        }

        return switch (this.rawLabel.charAt(this.rawLabel.length() - 1))
        {
            case 'X' -> 0xFFFF5252;
            case 'Y' -> 0xFF59D940;
            default -> 0xFF409EFF;
        };
    }

    private TrackpadLayout layout()
    {
        return new TrackpadLayout(this.x, this.y, this.w, this.h, this.isAxis() || "".equals(this.rawLabel));
    }
}
