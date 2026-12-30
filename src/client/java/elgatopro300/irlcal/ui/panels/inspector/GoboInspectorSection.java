package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.light.cookie.CookieArray;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.UISwitch;
import elgatopro300.irlcal.ui.elements.UITrackpad;
import elgatopro300.irlcal.ui.panels.timeline.TrackGroup;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Collapsible Gobo / Cookie projection inspector section for spot lights.
 */
public class GoboInspectorSection extends AccordionSection
{
    private final LightInstance light;
    private final Runnable onUpdate;
    private final UITrackpad trackGoboRotation;
    private final UITrackpad trackCookieScale;
    private final UISwitch cookieInvertSwitch;

    private boolean selectorExpanded;

    public GoboInspectorSection(LightInstance light, EditorSessionState session, Runnable onUpdate)
    {
        super(session, "gobo", TrackGroup.LIGHT.color);

        this.light = light;
        this.onUpdate = onUpdate;

        this.trackGoboRotation = new UITrackpad(UIKeys.PROP_GOBO_ROTATION_LABEL, light.goboRotation, 0F, 360F, val ->
        {
            this.light.goboRotation = val;

            if (this.onUpdate != null)
            {
                this.onUpdate.run();
            }
        }).setArrowStep(1F);

        this.trackCookieScale = new UITrackpad(UIKeys.PROP_COOKIE_SCALE, light.cookieScale, 0.1F, 4F, val ->
        {
            this.light.cookieScale = val;

            if (this.onUpdate != null)
            {
                this.onUpdate.run();
            }
        }).setArrowStep(0.05F);

        this.cookieInvertSwitch = new UISwitch(UIKeys.PROP_COOKIE_INVERT, light.cookieInvert, val ->
        {
            this.light.cookieInvert = val;

            if (this.onUpdate != null)
            {
                this.onUpdate.run();
            }
        });
    }

    @Override
    protected Icon getIcon()
    {
        return Icons.IMAGE;
    }

    @Override
    protected IKey getTitle()
    {
        return UIKeys.PANEL_GOBO;
    }

    @Override
    protected int getBodyHeight()
    {
        return ROW_STEP * (6 + (this.selectorExpanded ? 1 + CookieArray.available().size() : 0));
    }

    @Override
    protected boolean isAvailable()
    {
        return this.light.isDirectional();
    }

    @Override
    protected boolean clickBody(int mx, int my, int relativeMy, int btn, int x, int y, int w)
    {
        int drawY = y;

        if (InspectorUiHelper.isRowButtonHit(mx, relativeMy, x, drawY, w))
        {
            this.selectorExpanded = !this.selectorExpanded;
            return true;
        }

        drawY += ROW_STEP;

        if (this.selectorExpanded)
        {
            for (String name : this.collectGoboNames())
            {
                if (mx >= x + 12 && mx < x + w - 12 && relativeMy >= drawY && relativeMy < drawY + InspectorUiHelper.ELEMENT_H)
                {
                    this.light.goboName = name;
                    this.selectorExpanded = false;

                    if (this.onUpdate != null)
                    {
                        this.onUpdate.run();
                    }

                    return true;
                }

                drawY += ROW_STEP;
            }
        }

        if (this.trackGoboRotation.mouseClicked(mx, my, btn)
            || this.trackCookieScale.mouseClicked(mx, my, btn)
            || this.cookieInvertSwitch.mouseClicked(mx, my, btn))
        {
            return true;
        }

        drawY += ROW_STEP * 3;

        if (InspectorUiHelper.isRowButtonHit(mx, relativeMy, x, drawY, w))
        {
            CookieArray.reload();

            if (this.onUpdate != null)
            {
                this.onUpdate.run();
            }

            return true;
        }

        drawY += ROW_STEP;

        if (InspectorUiHelper.isRowButtonHit(mx, relativeMy, x, drawY, w))
        {
            this.openGoboFolder();
            return true;
        }

        return false;
    }

    @Override
    protected void renderBody(UIContext ctx, int x, int y, int w)
    {
        int drawY = y;

        InspectorUiHelper.renderPicker(ctx, x, drawY, w, UIKeys.PROP_GOBO_NAME.get(), this.light.goboName, this.selectorExpanded);
        drawY += ROW_STEP;

        if (this.selectorExpanded)
        {
            for (String name : this.collectGoboNames())
            {
                boolean hoverItem = ctx.mouseX >= x + 12 && ctx.mouseX < x + w - 12 && ctx.mouseY >= drawY && ctx.mouseY < drawY + InspectorUiHelper.ELEMENT_H;
                boolean isCurrent = name.equals(this.light.goboName);

                UITheme.drawSurfaceButton(ctx, x + 12, drawY, w - 24, InspectorUiHelper.ELEMENT_H, UITheme.ACCENT_PRIMARY, isCurrent, hoverItem);
                ctx.batcher.text(name, x + 18, drawY + 4, (isCurrent || hoverItem) ? UITheme.TEXT_ACTIVE : UITheme.TEXT_PRIMARY);
                drawY += ROW_STEP;
            }
        }

        InspectorUiHelper.renderTrack(ctx, this.trackGoboRotation, this.light.goboRotation, x, drawY, w);
        drawY += ROW_STEP;

        InspectorUiHelper.renderTrack(ctx, this.trackCookieScale, this.light.cookieScale, x, drawY, w);
        drawY += ROW_STEP;

        this.cookieInvertSwitch.setValue(this.light.cookieInvert);
        this.cookieInvertSwitch.resize(x, drawY, w, InspectorUiHelper.ELEMENT_H);
        this.cookieInvertSwitch.render(ctx);
        drawY += ROW_STEP;

        InspectorUiHelper.drawCenteredButton(ctx, x, drawY, w, UIKeys.PROP_GOBO_REFRESH.get());
        drawY += ROW_STEP;

        InspectorUiHelper.drawCenteredButton(ctx, x, drawY, w, UIKeys.PROP_GOBO_FOLDER.get());
    }

    private List<String> collectGoboNames()
    {
        List<String> names = new ArrayList<>();

        names.add("None");
        names.addAll(CookieArray.available());
        return names;
    }

    private void openGoboFolder()
    {
        try
        {
            Path gobosDir = CookieArray.dir();

            if (!Files.exists(gobosDir))
            {
                Files.createDirectories(gobosDir);
            }

            CalPlatform.openFile(gobosDir.toFile());
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }
}
