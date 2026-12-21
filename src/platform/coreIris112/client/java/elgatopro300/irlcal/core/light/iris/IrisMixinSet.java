package elgatopro300.irlcal.core.light.iris;

import java.util.List;
import java.util.Set;

/**
 * Iris-line specific mixins, appended to the shared mixin configs by their plugins.
 * Iris 1.12+: hide IRLite resources from Iris's layout, wire them per program, and
 * register the replay id as a draw uniform (Iris removed dynamic uniform holders).
 */
public final class IrisMixinSet
{
    /** Extra entries for {@code cal.client.mixins.json}, relative to its package. */
    public static final List<String> CLIENT = List.of("iris.IrlDiscoverFilterMixin", "iris.IrlPatchFilterMixin", "iris.IrlShaderBindingsMixin");
    /** Extra entries for {@code irlite.client.mixins.json}, relative to its package. */
    public static final List<String> IRLITE = List.of("iris.ReplayDrawUniformMixin");
    /** Fully qualified shared {@code irlite} mixins this Iris line must not apply. */
    public static final Set<String> IRLITE_SKIPPED = Set.of("elgatopro300.irlcal.bbs.mixin.client.iris.ReplayUniformMixin");

    private IrisMixinSet()
    {
    }
}
