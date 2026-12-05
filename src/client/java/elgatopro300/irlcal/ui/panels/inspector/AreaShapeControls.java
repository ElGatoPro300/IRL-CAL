package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.math.AreaLightMath;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.elements.UITrackpad;

/**
 * Rectangle rows of an area light (width, height, spread, edge softness, roll),
 * rendered inside {@link SpotDetailsInspectorSection} between rotation and distance.
 */
public class AreaShapeControls
{
    public static final int ROWS = 5;

    private final LightInstance light;
    private final UITrackpad trackWidth;
    private final UITrackpad trackHeight;
    private final UITrackpad trackSpread;
    private final UITrackpad trackSoftness;
    private final UITrackpad trackRoll;

    public AreaShapeControls(LightInstance light, Runnable onUpdate)
    {
        this.light = light;

        this.trackWidth = new UITrackpad(UIKeys.PROP_AREA_WIDTH, light.areaWidth, 0.05F, 64F, val ->
        {
            this.light.areaWidth = val;
            onUpdate.run();
        }).setArrowStep(0.25F);

        this.trackHeight = new UITrackpad(UIKeys.PROP_AREA_HEIGHT, light.areaHeight, 0.05F, 64F, val ->
        {
            this.light.areaHeight = val;
            onUpdate.run();
        }).setArrowStep(0.25F);

        this.trackSpread = new UITrackpad(UIKeys.PROP_AREA_SPREAD, light.areaSpread, AreaLightMath.MIN_SPREAD_DEG, AreaLightMath.MAX_SPREAD_DEG, val ->
        {
            this.light.areaSpread = val;
            onUpdate.run();
        }).setArrowStep(1F);

        this.trackSoftness = new UITrackpad(UIKeys.PROP_AREA_SOFTNESS, light.areaSoftness, 0F, 1F, val ->
        {
            this.light.areaSoftness = val;
            onUpdate.run();
        }).setArrowStep(0.05F);

        this.trackRoll = new UITrackpad(UIKeys.PROP_AREA_ROLL, light.areaRoll, -180F, 180F, val ->
        {
            this.light.areaRoll = val;
            onUpdate.run();
        }).setArrowStep(5F);
    }

    /**
     * Renders the rows starting at {@code drawY}; returns the y after the last row.
     */
    public int render(UIContext ctx, int x, int drawY, int w, int rowStep)
    {
        drawY = this.renderRow(ctx, this.trackWidth, this.light.areaWidth, x, drawY, w, rowStep);
        drawY = this.renderRow(ctx, this.trackHeight, this.light.areaHeight, x, drawY, w, rowStep);
        drawY = this.renderRow(ctx, this.trackSpread, this.light.areaSpread, x, drawY, w, rowStep);
        drawY = this.renderRow(ctx, this.trackSoftness, this.light.areaSoftness, x, drawY, w, rowStep);

        return this.renderRow(ctx, this.trackRoll, this.light.areaRoll, x, drawY, w, rowStep);
    }

    public boolean mouseClicked(int mx, int my, int btn)
    {
        return this.trackWidth.mouseClicked(mx, my, btn)
            || this.trackHeight.mouseClicked(mx, my, btn)
            || this.trackSpread.mouseClicked(mx, my, btn)
            || this.trackSoftness.mouseClicked(mx, my, btn)
            || this.trackRoll.mouseClicked(mx, my, btn);
    }

    public boolean mouseReleased(int mx, int my, int btn)
    {
        return this.trackWidth.mouseReleased(mx, my, btn)
            || this.trackHeight.mouseReleased(mx, my, btn)
            || this.trackSpread.mouseReleased(mx, my, btn)
            || this.trackSoftness.mouseReleased(mx, my, btn)
            || this.trackRoll.mouseReleased(mx, my, btn);
    }

    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy)
    {
        return this.trackWidth.mouseDragged(mx, my, btn, dx, dy)
            || this.trackHeight.mouseDragged(mx, my, btn, dx, dy)
            || this.trackSpread.mouseDragged(mx, my, btn, dx, dy)
            || this.trackSoftness.mouseDragged(mx, my, btn, dx, dy)
            || this.trackRoll.mouseDragged(mx, my, btn, dx, dy);
    }

    private int renderRow(UIContext ctx, UITrackpad track, float value, int x, int drawY, int w, int rowStep)
    {
        track.resize(x + 10, drawY, w - 20, InspectorUiHelper.ELEMENT_H);
        track.setValue(value);
        track.render(ctx);

        return drawY + rowStep;
    }
}
