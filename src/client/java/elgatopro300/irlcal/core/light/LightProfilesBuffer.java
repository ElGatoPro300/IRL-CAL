package elgatopro300.irlcal.core.light;

import elgatopro300.irlcal.core.gpu.LightBlock;

import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

/** Appended to SSBO7 without moving any legacy light or header field. */
final class LightProfilesBuffer
{
    static final int MAGIC = 0x49524C50;
    static final int OFFSET = 16 + LightBuffer.MAX_LIGHTS * LightBuffer.LIGHT_BYTES;
    static final int TARGET_OFFSET = OFFSET + LightBuffer.MAX_LIGHTS * LightProfile.BYTES;
    private static ByteBuffer profiles, targets;
    private static int gpuBytes;
    private static final LightProfile DEFAULT = new LightProfile();

    static void begin()
    {
        if (profiles == null) profiles = MemoryUtil.memAlloc(LightBuffer.MAX_LIGHTS * LightProfile.BYTES);
        if (targets == null) targets = MemoryUtil.memAlloc(4096);
        profiles.clear(); targets.clear();
    }

    static void add(LightProfile profile)
    {
        LightProfile p = profile == null ? DEFAULT : profile;
        p.write(profiles, targets.position()/4);
        if (p.selectedReplays) addTargets(p.replayIds);
        if (p.selectedLightReplays) addTargets(p.lightReplayIds);
    }

    private static void addTargets(int[] ids)
    {
        int required = Math.addExact(targets.position(), Math.multiplyExact(ids.length, 4));
        if (required > targets.capacity()) targets = MemoryUtil.memRealloc(targets, Math.max(required, targets.capacity()*2));
        for (int id : ids) targets.putInt(id);
    }

    /** Grows the light block when needed, before the legacy payload is uploaded. */
    static void prepare(LightBlock block, int lightCount)
    {
        while (profiles.position() < lightCount * LightProfile.BYTES) add(null);
        targets.position((int) Math.min(targets.position(), block.limit() - TARGET_OFFSET));
        int required = Math.addExact(TARGET_OFFSET, targets.position());
        if (gpuBytes < required)
        {
            gpuBytes = Math.max(required, TARGET_OFFSET + targets.capacity());
            block.allocate(gpuBytes);
        }
        profiles.flip(); targets.flip();
        if (profiles.hasRemaining()) block.write(OFFSET, profiles);
        if (targets.hasRemaining()) block.write(TARGET_OFFSET, targets);
    }

    static void delete()
    {
        if (profiles != null) MemoryUtil.memFree(profiles);
        if (targets != null) MemoryUtil.memFree(targets);
        profiles=null; targets=null; gpuBytes=0;
    }
}
