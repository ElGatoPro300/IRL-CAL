package elgatopro300.irlcal.ui.panels;

import elgatopro300.irlcal.animation.LightAnimation;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIElement;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.dock.EditorTab;
import elgatopro300.irlcal.ui.elements.UISwitch;
import elgatopro300.irlcal.ui.elements.UITrackpad;
import elgatopro300.irlcal.ui.panels.inspector.BaseInspectorSection;
import elgatopro300.irlcal.ui.panels.inspector.FlareInspectorSection;
import elgatopro300.irlcal.ui.panels.inspector.GoboInspectorSection;
import elgatopro300.irlcal.ui.panels.inspector.InspectorSection;
import elgatopro300.irlcal.ui.panels.inspector.ProfileEffectsInspectorSection;
import elgatopro300.irlcal.ui.panels.inspector.RowsInspectorSection;
import elgatopro300.irlcal.ui.panels.inspector.SpotDetailsInspectorSection;
import elgatopro300.irlcal.ui.panels.inspector.TransformInspectorSection;
import elgatopro300.irlcal.ui.panels.timeline.TrackGroup;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Options of the selected light: stacks and scrolls the sections of the open tab. */
public class LightInspectorPanel extends UIElement
{
    private static final int TITLE_H = 22;
    private static final int CONTENT_Y = TITLE_H + 3;

    private final LightInstance light;
    private final EditorSessionState session;
    private final Runnable onUpdate;
    private final Map<EditorTab, List<InspectorSection>> sections = new EnumMap<>(EditorTab.class);
    private final BaseInspectorSection baseSection;

    private EditorTab shownTab;
    private int scrollY;
    private int contentH;

    public LightInspectorPanel(LightInstance light, EditorSessionState session, Runnable onUpdate)
    {
        this.light = light;
        this.session = session;
        this.onUpdate = onUpdate;
        this.baseSection = new BaseInspectorSection(light, session, onUpdate);

        this.sections.put(EditorTab.TRANSFORM, List.of(new TransformInspectorSection(light, session, onUpdate)));
        this.sections.put(EditorTab.LIGHT, List.of(this.baseSection, new SpotDetailsInspectorSection(light, session, onUpdate), this.createExclusions()));
        this.sections.put(EditorTab.FOG, List.of(this.createFog(), this.createShadows(), new ProfileEffectsInspectorSection(light, session, onUpdate)));
        this.sections.put(EditorTab.TEXTURE, List.of(new GoboInspectorSection(light, session, onUpdate), new FlareInspectorSection(light, session, onUpdate)));
        this.sections.put(EditorTab.ANIMATION, List.of(this.createAnimation()));
    }

    private RowsInspectorSection createExclusions()
    {
        return new RowsInspectorSection(this.session, "exclusions", TrackGroup.LIGHT.color, Icons.INVISIBLE, UIKeys.PANEL_EXCLUSIONS, () -> true)
            .toggle(new UISwitch(UIKeys.PROP_ENTITIES_ONLY, this.light.entitiesOnly, (value) ->
            {
                this.light.entitiesOnly = value;
                this.onUpdate.run();
            }), () -> this.light.entitiesOnly)
            .toggle(new UISwitch(UIKeys.PROP_BLOCKS_ONLY, this.light.blocksOnly, (value) ->
            {
                this.light.blocksOnly = value;
                this.onUpdate.run();
            }), () -> this.light.blocksOnly);
    }

    private RowsInspectorSection createFog()
    {
        return new RowsInspectorSection(this.session, "fog", TrackGroup.FOG.color, Icons.PARTICLE, UIKeys.PANEL_VOLUMETRIC_FOG, () -> this.light.fogEnabled)
            .toggle(new UISwitch(UIKeys.PANEL_FOG_ENABLED, this.light.fogEnabled, (value) ->
            {
                this.light.fogEnabled = value;
                this.onUpdate.run();
            }), () -> this.light.fogEnabled)
            .trackpad(new UITrackpad(UIKeys.PANEL_FOG_DISPERSION, this.light.beamStrength, 0F, 50F, (value) ->
            {
                this.light.beamStrength = value;
                this.onUpdate.run();
            }).setArrowStep(0.05F), () -> this.light.beamStrength)
            .trackpad(new UITrackpad(UIKeys.PANEL_FOG_DENSITY, this.light.vlDensity, 0.005F, 0.5F, (value) ->
            {
                this.light.vlDensity = value;
                this.onUpdate.run();
            }).setArrowStep(0.005F), () -> this.light.vlDensity)
            .trackpad(new UITrackpad(UIKeys.PANEL_FOG_ANISOTROPY, this.light.anisotropy, -0.95F, 0.95F, (value) ->
            {
                this.light.anisotropy = value;
                this.onUpdate.run();
            }).setArrowStep(0.05F), () -> this.light.anisotropy);
    }

    private RowsInspectorSection createShadows()
    {
        return new RowsInspectorSection(this.session, "shadows", TrackGroup.FOG.color, Icons.FADING, UIKeys.PANEL_SHADOWS, () -> this.light.shadowEnabled)
            .toggle(new UISwitch(UIKeys.PANEL_SHADOW_ENABLED, this.light.shadowEnabled, (value) ->
            {
                this.light.shadowEnabled = value;
                this.onUpdate.run();
            }), () -> this.light.shadowEnabled)
            .trackpad(new UITrackpad(UIKeys.PROP_SHADOW_SOFTNESS_LABEL, this.light.bulbSize, 0F, 2F, (value) ->
            {
                this.light.bulbSize = value;
                this.onUpdate.run();
            }).setArrowStep(0.1F), () -> this.light.bulbSize);
    }

    private RowsInspectorSection createAnimation()
    {
        return new RowsInspectorSection(this.session, "animation", TrackGroup.EFFECTS.color, Icons.FILM, UIKeys.ANIMATIONS, () -> true)
            .toggle(new UISwitch(UIKeys.PANEL_FOG_ENABLED, this.isAnimated(), this::setAnimated), this::isAnimated);
    }

    /** End of the sections of the open tab, from the top of the panel. */
    public int getContentBottom()
    {
        return CONTENT_Y + this.contentH;
    }

    /** True while the name or the color of the light is being typed. */
    public boolean isTyping()
    {
        return this.session.tab == EditorTab.LIGHT && this.baseSection.isTyping();
    }

    @Override
    public void render(UIContext ctx)
    {
        if (this.shownTab != this.session.tab)
        {
            this.shownTab = this.session.tab;
            this.scrollY = 0;
            this.contentH = 0;
            this.baseSection.unfocus();
        }

        this.renderTitle(ctx);
        this.scrollTo(this.scrollY);
        ctx.batcher.clip(this.x + 2, this.y + CONTENT_Y, this.w - 4, this.h - CONTENT_Y - 2);

        int start = this.y + CONTENT_Y + this.scrollY;
        int sectionY = start;

        for (InspectorSection section : this.openSections())
        {
            sectionY = section.render(ctx, this.x, sectionY, this.w);
        }

        this.contentH = sectionY - start;
        ctx.batcher.unclip();
    }

    @Override
    public boolean mouseClicked(int mx, int my, int btn)
    {
        this.baseSection.unfocus();

        /* The rows that are scrolled out of the list are still there */
        if (!this.isHovered(mx, my) || my < this.y + CONTENT_Y)
        {
            return false;
        }

        int sectionY = this.y + CONTENT_Y;

        for (InspectorSection section : this.openSections())
        {
            if (section.mouseClicked(mx, my, my - this.scrollY, btn, this.x, sectionY, this.w))
            {
                return true;
            }

            sectionY += (int) section.getOccupiedHeight();
        }

        return false;
    }

    @Override
    public boolean mouseReleased(int mx, int my, int btn)
    {
        return this.baseSection.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy)
    {
        return this.session.tab == EditorTab.LIGHT && this.baseSection.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean scroll(int mx, int my, double amount)
    {
        this.scrollTo(this.scrollY + (int) (amount * 16D));

        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int action)
    {
        return this.session.tab == EditorTab.LIGHT && this.baseSection.keyPressed(key, scan, action);
    }

    @Override
    public boolean charTyped(char character, int modifiers)
    {
        return this.session.tab == EditorTab.LIGHT && this.baseSection.charTyped(character, modifiers);
    }

    private List<InspectorSection> openSections()
    {
        return this.sections.getOrDefault(this.session.tab, List.of());
    }

    /** Which light is being edited, for every tab to tell. */
    private void renderTitle(UIContext ctx)
    {
        int color = 0xFF000000 | ((int) (this.light.r * 255F) << 16) | ((int) (this.light.g * 255F) << 8) | (int) (this.light.b * 255F);
        String title = this.light.name;

        if (title == null || title.isEmpty())
        {
            title = (this.light.isArea() ? UIKeys.PANEL_AREA_TITLE : this.light.isSpot() ? UIKeys.PANEL_SPOT_TITLE : UIKeys.PANEL_POINT_TITLE).get();
        }

        ctx.batcher.box(this.x + 6, this.y + 6, this.x + 10, this.y + 16, color);
        ctx.batcher.icon(this.light.isDirectional() ? Icons.FRUSTUM : Icons.LIGHT, this.x + 13, this.y + 3, color);
        ctx.batcher.text(UITheme.trimToWidth(title, this.w - 38), this.x + 32, this.y + 7, UITheme.TEXT_PRIMARY);
        UITheme.drawDividerH(ctx, this.x, this.y + TITLE_H, this.w);
    }

    private boolean isAnimated()
    {
        return this.light.animation != null && this.light.animation.enabled;
    }

    private void setAnimated(boolean animated)
    {
        if (this.light.animation == null)
        {
            this.light.animation = new LightAnimation();
        }

        if (animated)
        {
            this.light.animation.enabled = true;
            this.light.animation.resetBase();
        }
        else
        {
            this.light.animation.disable(this.light);
        }

        this.onUpdate.run();
    }

    private void scrollTo(int offset)
    {
        this.scrollY = Math.max(Math.min(0, this.h - CONTENT_Y - 2 - this.contentH), Math.min(0, offset));
    }
}
