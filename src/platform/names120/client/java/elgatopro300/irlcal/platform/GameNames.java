package elgatopro300.irlcal.platform;

import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;

import net.minecraft.client.Camera;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** The game members used by the shared code that Mojang renamed between versions: 1.20.1 to 1.21.1. */
public final class GameNames
{
    private GameNames()
    {}

    public static float pitch(Camera camera)
    {
        return camera.getXRot();
    }

    public static float yaw(Camera camera)
    {
        return camera.getYRot();
    }

    public static int minY(LevelChunk chunk)
    {
        return chunk.getMinBuildHeight();
    }

    /** Id of the dimension, as {@code minecraft:overworld}. */
    public static String dimensionId(Level level)
    {
        return level.dimension().location().toString();
    }

    /** Id of the dimension without its namespace. */
    public static String dimensionPath(Level level)
    {
        return level.dimension().location().getPath();
    }

    /** Runs the task each time the client resources are loaded again. */
    public static void onResourceReload(ResourceLocation id, Runnable task)
    {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
            new SimpleSynchronousResourceReloadListener()
            {
                @Override
                public ResourceLocation getFabricId()
                {
                    return id;
                }

                @Override
                public void onResourceManagerReload(ResourceManager manager)
                {
                    task.run();
                }
            }
        );
    }
}
