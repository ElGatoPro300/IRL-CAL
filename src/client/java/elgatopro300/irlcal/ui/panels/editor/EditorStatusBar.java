package elgatopro300.irlcal.ui.panels.editor;

import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightKind;
import elgatopro300.irlcal.manager.LightManager;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.EditorSettings;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.input.KeyNameHelper;
import elgatopro300.irlcal.ui.state.EditorSessionState;

/**
 * Renders the bottom BBS CML 3.0-styled status HUD (light counts, camera speed,
 * crisp keycap badges for pressed keys, optional debug coordinates).
 */
public class EditorStatusBar
{
    public static final int HEIGHT = 20;

    public void renderStatusBar(UIContext ctx, EditorSessionState session, int x, int width, int barY)
    {
        ctx.batcher.box(x, barY, x + width, barY + HEIGHT, UITheme.surfaceDarkest());
        UITheme.drawDividerH(ctx, x, barY, width);

        int pointCount = LightManager.INSTANCE.getPointLights().size();
        int spotCount = LightManager.INSTANCE.getSpotLights().size();
        int totalLights = pointCount + spotCount + LightManager.INSTANCE.getLights(LightKind.AREA).size();
        int leftX = x + 8;

        if (Icons.LIGHT != null)
        {
            ctx.batcher.icon(Icons.LIGHT, leftX, barY + 2, UITheme.primaryColor());
            leftX += 18;
        }

        String lightsLabel = UIKeys.STATUS_LIGHTS_COUNT.get(totalLights, pointCount, spotCount);

        ctx.batcher.text(lightsLabel, leftX, barY + 6, UITheme.TEXT_SECONDARY);
        leftX += CalPlatform.textWidth(lightsLabel) + 12;

        if (EditorSettings.INSTANCE.showDebugCoords)
        {
            UITheme.drawDividerV(ctx, leftX - 6, barY + 4, HEIGHT - 8);
            ctx.batcher.text(UIKeys.MOUSE_POS.get(ctx.mouseX, ctx.mouseY), leftX, barY + 6, UITheme.TEXT_MUTED);
        }

        String scrollStr = UIKeys.SCROLL_VALUE.get(session.lastScrollY);
        int scrollW = CalPlatform.textWidth(scrollStr);
        int centerX = x + (width - scrollW) / 2;

        /* In a narrow window there is only room for the lights */
        if (centerX - 18 >= leftX)
        {
            ctx.batcher.icon(Icons.CAMERA, centerX - 18, barY + 2, UITheme.TEXT_MUTED);
            ctx.batcher.text(scrollStr, centerX, barY + 6, UITheme.TEXT_SECONDARY);
        }

        this.renderPressedKeyCaps(ctx, session, x + width, barY);
    }

    private void renderPressedKeyCaps(UIContext ctx, EditorSessionState session, int right, int barY)
    {
        if (session.currentlyPressedKeys.isEmpty())
        {
            return;
        }

        String formatted = KeyNameHelper.formatPressedKeys(session.currentlyPressedKeys);

        if (formatted == null || formatted.isEmpty() || formatted.equals("-"))
        {
            return;
        }

        String[] parts = formatted.split("\\+");
        int rightX = right - 8;

        for (int i = parts.length - 1; i >= 0; i--)
        {
            String key = parts[i].trim();

            if (key.isEmpty())
            {
                continue;
            }

            int capW = Math.max(18, CalPlatform.textWidth(key) + 10);

            rightX -= capW;
            UITheme.drawKeyCap(ctx, key, rightX, barY + 3);
            rightX -= 4;
        }
    }
}
