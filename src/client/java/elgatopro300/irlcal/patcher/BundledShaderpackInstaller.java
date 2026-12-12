package elgatopro300.irlcal.patcher;

import elgatopro300.irlcal.core.patcher.Shaderpacks;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

/**
 * Ensures the bundled vanilla-look IRL CAL shaderpack is present and up to date
 * inside the user's {@code shaderpacks/} directory.
 */
public final class BundledShaderpackInstaller
{
    public static final String PACK_NAME = "vanilla_v1.0_IRLCAL.zip";

    private static final String[] LEGACY_PACK_NAMES = {"vanilla_IRLCAL.zip"};
    private static final String RESOURCE_PATH = "/assets/cal/assets/shaderpacks/" + PACK_NAME;
    private static final Logger LOG = LoggerFactory.getLogger("IRL CAL");

    private BundledShaderpackInstaller()
    {}

    /**
     * Copies {@value #PACK_NAME} into {@link Shaderpacks#dir()} when missing or
     * outdated compared to the copy bundled inside the mod JAR.
     */
    public static void ensureInstalled()
    {
        byte[] bundled = readBundled();

        if (bundled == null)
        {
            return;
        }

        try
        {
            Path dir = Shaderpacks.dir();
            Files.createDirectories(dir);

            for (String legacy : LEGACY_PACK_NAMES)
            {
                Files.deleteIfExists(dir.resolve(legacy));
            }

            Path target = dir.resolve(PACK_NAME);
            boolean existed = Files.isRegularFile(target);

            if (existed && isUpToDate(target, bundled))
            {
                return;
            }

            writeAtomically(dir, target, bundled);
            LOG.info("{} bundled shaderpack '{}' at {}", existed ? "Updated" : "Installed", PACK_NAME, target);
        }
        catch (IOException | RuntimeException e)
        {
            LOG.warn("Failed to pre-install bundled shaderpack '{}': {}", PACK_NAME, e.toString());
        }
    }

    private static byte[] readBundled()
    {
        try (InputStream in = BundledShaderpackInstaller.class.getResourceAsStream(RESOURCE_PATH))
        {
            if (in == null)
            {
                LOG.warn("Bundled shaderpack resource not found: {}", RESOURCE_PATH);

                return null;
            }

            return in.readAllBytes();
        }
        catch (IOException e)
        {
            LOG.warn("Failed to read bundled shaderpack resource {}: {}", RESOURCE_PATH, e.toString());

            return null;
        }
    }

    private static boolean isUpToDate(Path target, byte[] bundled) throws IOException
    {
        if (Files.size(target) != bundled.length)
        {
            return false;
        }

        return Arrays.equals(Files.readAllBytes(target), bundled);
    }

    private static void writeAtomically(Path dir, Path target, byte[] data) throws IOException
    {
        Path tmp = dir.resolve(PACK_NAME + ".tmp");

        try
        {
            Files.write(tmp, data);

            try
            {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
            catch (AtomicMoveNotSupportedException e)
            {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        finally
        {
            Files.deleteIfExists(tmp);
        }
    }
}
