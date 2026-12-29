package elgatopro300.irlcal.core.patcher;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The installed shaderpacks that this patcher made, and which of them have an older version of their patch: those
 * keep working, but without what was added to the lights since then.
 */
public final class PatchedPacks
{
    private static final Logger LOG = LoggerFactory.getLogger("irl-patcher");

    private final Set<String> patched = new HashSet<>();
    private final Set<String> outdated = new HashSet<>();

    /**
     * Compares the marker of each pack with the patch of the same name. A pack whose patch is not installed is not
     * called outdated, as there is nothing to patch it again with.
     */
    public static PatchedPacks scan(List<String> packs, List<Path> patches)
    {
        PatchedPacks result = new PatchedPacks();
        Map<String, Set<String>> fingerprints = readFingerprints(patches);

        for (String pack : packs)
        {
            Map<String, String> marker;

            try
            {
                marker = IrlPatchApplier.readMarker(Shaderpacks.packPath(pack));
            }
            catch (IOException | RuntimeException e)
            {
                LOG.debug("Could not read the marker of {}: {}", pack, e.toString());
                continue;
            }

            if (marker.isEmpty())
            {
                continue;
            }

            Set<String> current = fingerprints.get(marker.get(IrlPatchApplier.MARKER_PATCH));

            result.patched.add(pack);

            if (current != null && !current.contains(marker.getOrDefault(IrlPatchApplier.MARKER_FINGERPRINT, "")))
            {
                result.outdated.add(pack);
            }
        }

        return result;
    }

    private static Map<String, Set<String>> readFingerprints(List<Path> patches)
    {
        Map<String, Set<String>> fingerprints = new HashMap<>();

        for (Path path : patches)
        {
            try
            {
                IrlPatch patch = IrlPatchParser.parse(Files.readString(path, StandardCharsets.UTF_8));

                fingerprints.computeIfAbsent(patch.name, (name) -> new HashSet<>()).add(patch.fingerprint);
            }
            catch (IOException | IrlPatchParser.ParseException e)
            {
                LOG.debug("Could not read the patch {}: {}", path, e.toString());
            }
        }

        return fingerprints;
    }

    public boolean isPatched(String pack)
    {
        return this.patched.contains(pack);
    }

    public boolean isOutdated(String pack)
    {
        return this.outdated.contains(pack);
    }

    public int countOutdated()
    {
        return this.outdated.size();
    }

    /**
     * The only pack a patch can be for, or null when there is none or more than one. The ones that are already
     * patched do not count, as a patch needs the original.
     */
    public String findSource(List<String> packs, String target)
    {
        String found = null;

        for (String pack : packs)
        {
            if (this.isPatched(pack) || !Shaderpacks.packMatchesTarget(pack, target))
            {
                continue;
            }

            if (found != null)
            {
                return null;
            }

            found = pack;
        }

        return found;
    }
}
