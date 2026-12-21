package elgatopro300.irlcal.core.light.iris;

import java.util.List;
import java.util.Set;

/**
 * Iris-line specific mixins, appended to the shared mixin configs by their plugins.
 * Iris 1.7-1.11: register IRLite samplers on {@code ProgramSamplers.Builder} and
 * rebind array-backed ones in {@code SamplerBinding}.
 */
public final class IrisMixinSet
{
    /** Extra entries for {@code cal.client.mixins.json}, relative to its package. */
    public static final List<String> CLIENT = List.of("iris.ProgramSamplersBuilderMixin", "iris.SamplerBindingCubeArrayMixin");
    /** Extra entries for {@code irlite.client.mixins.json}, relative to its package. */
    public static final List<String> IRLITE = List.of();
    /** Fully qualified shared {@code irlite} mixins this Iris line must not apply. */
    public static final Set<String> IRLITE_SKIPPED = Set.of();

    private IrisMixinSet()
    {
    }
}
