package elgatopro300.irlcal.core.platform.pearl;

import elgatopro300.irlcal.core.gpu.GpuTimer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.GpuQueryPool;

import java.util.BitSet;
import java.util.OptionalLong;

/** {@link GpuTimer} with a pair of RenderPearl timestamps per measurement. */
public final class PearlTimer implements GpuTimer
{
    private static final int LIMIT = 1024;

    private final BitSet used = new BitSet(LIMIT);
    /** Given up while the GPU may still write them, so they are only reused once their result arrives. */
    private final BitSet discarded = new BitSet(LIMIT);
    private GpuQueryPool pool;

    @Override
    public int begin()
    {
        this.reclaim();

        int id = this.used.nextClearBit(0);

        if (id >= LIMIT)
        {
            return FULL;
        }

        if (this.pool == null)
        {
            this.pool = RenderSystem.getDevice().createTimestampQueryPool(LIMIT * 2);
        }

        this.used.set(id);
        RenderSystem.getDevice().createCommandEncoder().writeTimestamp(this.pool, id * 2);

        return id;
    }

    @Override
    public boolean end(int id)
    {
        RenderSystem.getDevice().createCommandEncoder().writeTimestamp(this.pool, id * 2 + 1);

        return true;
    }

    @Override
    public long poll(int id)
    {
        OptionalLong[] values = this.pool.getValues(id * 2, 2);

        if (values[0].isEmpty() || values[1].isEmpty())
        {
            return PENDING;
        }

        this.used.clear(id);

        long ticks = Math.max(0L, values[1].getAsLong() - values[0].getAsLong());

        return (long) (ticks * (double) RenderSystem.getDevice().getDeviceInfo().timestampPeriod());
    }

    @Override
    public void discard(int id)
    {
        this.discarded.set(id);
    }

    private void reclaim()
    {
        for (int id = this.discarded.nextSetBit(0); id >= 0; id = this.discarded.nextSetBit(id + 1))
        {
            if (this.poll(id) != PENDING)
            {
                this.discarded.clear(id);
            }
        }
    }
}
