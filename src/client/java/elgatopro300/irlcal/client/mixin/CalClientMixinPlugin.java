package elgatopro300.irlcal.client.mixin;

import elgatopro300.irlcal.core.light.iris.IrisMixinSet;
import elgatopro300.irlcal.core.platform.GlMixinSet;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import org.objectweb.asm.tree.ClassNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Appends the version-specific client mixins chosen by the active {@code coreIris*}
 * and {@code coreGl*} adapters, so the shared {@code cal.client.mixins.json} never
 * names a class that only exists for some Iris or Minecraft versions.
 */
public final class CalClientMixinPlugin implements IMixinConfigPlugin
{
    @Override
    public void onLoad(String mixinPackage)
    {}

    @Override
    public String getRefMapperConfig()
    {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName)
    {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets)
    {}

    @Override
    public List<String> getMixins()
    {
        List<String> mixins = new ArrayList<>(IrisMixinSet.CLIENT);

        mixins.addAll(GlMixinSet.CLIENT);

        return mixins;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo)
    {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo)
    {}
}
