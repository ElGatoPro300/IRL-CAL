package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.LightKind;
import elgatopro300.irlcal.manager.LightManager;
import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.platform.CalInputKeys;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.UIColorPicker;
import elgatopro300.irlcal.ui.elements.UITrackpad;

/** What every light has: its name, its type, its intensity and its color. */
public class BaseInspectorSection implements InspectorSection
{
    private static final int ROW_STEP = InspectorUiHelper.ELEMENT_H + InspectorUiHelper.GAP;
    private static final int PICKER_H = 110;

    private final LightInstance light;
    private final Runnable onUpdate;
    private final UITrackpad intensity;

    private UIColorPicker color;
    private boolean expanded = true;
    private boolean nameFocused;
    private int nameCursor;
    private float animHeight = -1F;

    public BaseInspectorSection(LightInstance light, Runnable onUpdate)
    {
        this.light = light;
        this.onUpdate = onUpdate;
        this.intensity = new UITrackpad(UIKeys.PROP_INTENSITY, light.intensity, 0F, 20F, (value) ->
        {
            this.light.intensity = value;
            this.onUpdate.run();
        }).setArrowStep(0.05F);
        this.color = new UIColorPicker(light.r, light.g, light.b, () ->
        {
            this.light.r = this.color.getR();
            this.light.g = this.color.getG();
            this.light.b = this.color.getB();
            this.onUpdate.run();
        });
    }

    /** True while the name or the color of the light is being typed. */
    public boolean isTyping()
    {
        return this.nameFocused || this.expanded && this.color.isTyping();
    }

    public void unfocus()
    {
        this.nameFocused = false;
    }

    @Override
    public float getOccupiedHeight()
    {
        return InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP + (int) Math.max(0F, this.animHeight);
    }

    @Override
    public int render(UIContext ctx, int x, int y, int w)
    {
        this.animHeight = InspectorUiHelper.animateHeight(this.animHeight, this.expanded ? ROW_STEP * 3 + PICKER_H + InspectorUiHelper.GAP : 0F);
        InspectorUiHelper.drawAccordionHeader(ctx, x, y, w, this.expanded, Icons.LIGHT, UITheme.TEXT_SECONDARY, UIKeys.LIGHT_SETTINGS.get(), 0, 0);

        int rowY = y + InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP;
        int height = (int) this.animHeight;

        if (height <= 0)
        {
            return rowY;
        }

        ctx.batcher.clip(x + 2, rowY, w - 4, height);
        this.renderName(ctx, x, rowY, w);
        this.renderTypes(ctx, x, rowY + ROW_STEP, w);
        this.intensity.resize(x + 10, rowY + ROW_STEP * 2, w - 20, InspectorUiHelper.ELEMENT_H);
        this.intensity.setValue(this.light.intensity);
        this.intensity.render(ctx);
        this.color.resize(x + 10, rowY + ROW_STEP * 3, w - 20, PICKER_H);
        this.color.setColors(this.light.r, this.light.g, this.light.b);
        this.color.render(ctx);
        ctx.batcher.unclip();

        return rowY + height;
    }

    @Override
    public boolean mouseClicked(int mx, int my, int relativeMy, int btn, int x, int y, int w)
    {
        this.nameFocused = false;

        if (InspectorUiHelper.isHeaderHit(mx, relativeMy, x, y, w))
        {
            this.expanded = !this.expanded;

            return true;
        }

        if (!this.expanded)
        {
            return false;
        }

        int rowY = y + InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP;

        if (InspectorUiHelper.isRowButtonHit(mx, relativeMy, x, rowY, w))
        {
            this.nameFocused = true;
            this.nameCursor = this.name().length();

            return true;
        }

        if (InspectorUiHelper.isRowButtonHit(mx, relativeMy, x, rowY + ROW_STEP, w))
        {
            this.pickType(mx - x - 10, typeWidth(w));

            return true;
        }

        return this.intensity.mouseClicked(mx, my, btn) || this.color.mouseClicked(mx, my, btn);
    }

    public boolean mouseReleased(int mx, int my, int btn)
    {
        return this.color.mouseReleased(mx, my, btn);
    }

    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy)
    {
        return this.color.mouseDragged(mx, my, btn, dx, dy);
    }

    public boolean keyPressed(int key, int scan, int action)
    {
        if (!this.nameFocused)
        {
            return this.expanded && this.color.keyPressed(key, scan, action);
        }

        String name = this.name();
        int cursor = Math.min(this.nameCursor, name.length());

        if (key == CalInputKeys.KEY_LEFT)
        {
            this.nameCursor = Math.max(0, cursor - 1);
        }
        else if (key == CalInputKeys.KEY_RIGHT)
        {
            this.nameCursor = Math.min(name.length(), cursor + 1);
        }
        else if (key == CalInputKeys.KEY_BACKSPACE && cursor > 0)
        {
            this.light.name = name.substring(0, cursor - 1) + name.substring(cursor);
            this.nameCursor = cursor - 1;
        }
        else if (key == CalInputKeys.KEY_DELETE && cursor < name.length())
        {
            this.light.name = name.substring(0, cursor) + name.substring(cursor + 1);
        }
        else if (key == CalInputKeys.KEY_ENTER || key == CalInputKeys.KEY_KP_ENTER || key == CalInputKeys.KEY_ESCAPE)
        {
            this.nameFocused = false;
        }

        return true;
    }

    public boolean charTyped(char character, int modifiers)
    {
        if (!this.nameFocused)
        {
            return this.expanded && this.color.charTyped(character, modifiers);
        }

        if (!Character.isISOControl(character))
        {
            String name = this.name();
            int cursor = Math.min(this.nameCursor, name.length());

            this.light.name = name.substring(0, cursor) + character + name.substring(cursor);
            this.nameCursor = cursor + 1;
        }

        return true;
    }

    private String name()
    {
        return this.light.name == null ? "" : this.light.name;
    }

    private void pickType(int offset, int width)
    {
        int index = offset / (width + 2);
        LightKind[] kinds = LightKind.values();

        if (index < kinds.length && offset % (width + 2) < width && this.light.kind != kinds[index])
        {
            UndoManager.pushState();
            LightManager.INSTANCE.convertLightType(this.light.id, kinds[index]);
        }
    }

    private void renderName(UIContext ctx, int x, int y, int w)
    {
        String name = this.name();

        ctx.batcher.box(x + 10, y, x + w - 10, y + InspectorUiHelper.ELEMENT_H, UITheme.SURFACE_RECESSED);
        ctx.batcher.outline(x + 10, y, x + w - 10, y + InspectorUiHelper.ELEMENT_H, this.nameFocused ? UITheme.ACCENT_PRIMARY : UITheme.OUTLINE_CONTROL, 1);

        if (name.isEmpty() && !this.nameFocused)
        {
            ctx.batcher.text(UIKeys.RENAME_PLACEHOLDER.get(), x + 16, y + 4, UITheme.TEXT_MUTED);

            return;
        }

        ctx.batcher.text(name, x + 16, y + 4, UITheme.TEXT_ACTIVE);

        if (this.nameFocused && System.currentTimeMillis() / 500L % 2L == 0L)
        {
            int cursorX = x + 16 + CalPlatform.textWidth(name.substring(0, Math.min(this.nameCursor, name.length())));

            ctx.batcher.box(cursorX, y + 3, cursorX + 1, y + 13, UITheme.TEXT_ACTIVE);
        }
    }

    private void renderTypes(UIContext ctx, int x, int y, int w)
    {
        int width = typeWidth(w);
        LightKind[] kinds = LightKind.values();

        for (int i = 0; i < kinds.length; i++)
        {
            int buttonX = x + 10 + (width + 2) * i;
            String label = UITheme.trimToWidth(InspectorUiHelper.kindLabel(kinds[i]), width - 4);
            boolean active = this.light.kind == kinds[i];
            boolean hover = ctx.mouseX >= buttonX && ctx.mouseX < buttonX + width && ctx.mouseY >= y && ctx.mouseY < y + InspectorUiHelper.ELEMENT_H;

            UITheme.drawSurfaceButton(ctx, buttonX, y, width, InspectorUiHelper.ELEMENT_H, UITheme.ACCENT_PRIMARY, active, hover);
            ctx.batcher.text(label, buttonX + (width - CalPlatform.textWidth(label)) / 2, y + 4, active || hover ? UITheme.TEXT_ACTIVE : UITheme.TEXT_SECONDARY);
        }
    }

    private static int typeWidth(int w)
    {
        int count = LightKind.values().length;

        return (w - 20 - 2 * (count - 1)) / count;
    }
}
