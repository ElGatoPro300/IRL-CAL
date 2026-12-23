package elgatopro300.irlcal.core.platform;

import java.util.List;

/** Client mixins this OpenGL adapter adds to cal.client.mixins.json. This Minecraft line only needs to add its own interface elements. */
public final class GlMixinSet
{
    public static final List<String> CLIENT = List.of("GuiElementsMixin");

    private GlMixinSet()
    {
    }
}
