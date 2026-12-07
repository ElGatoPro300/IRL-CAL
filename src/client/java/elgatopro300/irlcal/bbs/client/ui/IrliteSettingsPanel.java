package elgatopro300.irlcal.bbs.client.ui;

import elgatopro300.irlcal.bbs.IrliteConfig;
import elgatopro300.irlcal.bbs.client.ui.debug.UIDebugSection;
import elgatopro300.irlcal.bbs.client.ui.patcher.UIPatcherSection;
import elgatopro300.irlcal.bbs.client.ui.presets.UIPresetSection;

import mchorse.bbs_mod.api.client.events.SettingsPanelEvents;
import mchorse.bbs_mod.ui.framework.elements.IUIElement;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UIScrollView;

/** The widgets IRLights adds to its own categories of BBS's settings panel. */
public final class IrliteSettingsPanel
{
    private static final String MODULE = "irlights";

    private IrliteSettingsPanel()
    {}

    /** Mode labels are translated each time, so a language switch shows up the next time the options are built. */
    public static void beforeOptions(SettingsPanelEvents.Options options)
    {
        if (!isOurs(options))
        {
            return;
        }

        IrliteConfig.values().shadowQuality.modes(IRLightsUIKeys.LOW, IRLightsUIKeys.MEDIUM, IRLightsUIKeys.HIGH, IRLightsUIKeys.ULTRA);
        IrliteConfig.values().outlineTarget.modes(IRLightsUIKeys.ALL, IRLightsUIKeys.ENTITIES, IRLightsUIKeys.BLOCKS);
    }

    public static void afterOptions(SettingsPanelEvents.Options options)
    {
        if (!isOurs(options) || options.filter() == null)
        {
            return;
        }

        String id = options.category().getId();

        if ("presets".equals(id))
        {
            appendPresets(options.options(), options.refresh());
        }
        else if ("patcher".equals(id))
        {
            UIPatcherSection.append(options.options(), options.refresh());
        }
    }

    /* Category ids are only unique within one settings owner */
    private static boolean isOurs(SettingsPanelEvents.Options options)
    {
        return MODULE.equals(options.settings().getId());
    }

    /** Presets go directly under the section header, above the knobs they drive; the debug section goes to the bottom. */
    private static void appendPresets(UIScrollView list, Runnable refresh)
    {
        IUIElement anchor = list.getChildren().isEmpty() ? null : list.getChildren().get(0);

        for (UIElement element : UIPresetSection.build(refresh))
        {
            if (anchor == null)
            {
                list.prepend(element);
            }
            else
            {
                list.addAfter(anchor, element);
            }

            anchor = element;
        }

        UIDebugSection.append(list, refresh);
    }
}
