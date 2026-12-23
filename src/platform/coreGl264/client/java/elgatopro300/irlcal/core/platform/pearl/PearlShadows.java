package elgatopro300.irlcal.core.platform.pearl;

import elgatopro300.irlcal.core.gpu.NativeDepthAtlas;
import elgatopro300.irlcal.core.gpu.NativeShadowFilter;
import elgatopro300.irlcal.core.gpu.NativeShadows;
import elgatopro300.irlcal.core.light.shadow.PearlPointMoments;
import elgatopro300.irlcal.core.light.shadow.PearlPointPyramid;
import elgatopro300.irlcal.core.light.shadow.PearlSpotMoments;
import elgatopro300.irlcal.core.light.shadow.PearlSpotPyramid;
import elgatopro300.irlcal.core.light.shadow.ShadowPattern;
import elgatopro300.irlcal.core.light.shadow.ShadowTintRegion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;

import org.joml.Matrix4f;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import org.lwjgl.system.MemoryUtil;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shadow tiles as depth-only passes. Draws are queued and the pass opens in
 * {@link #end}, because nothing can be uploaded while a pass is open and models
 * drawn by other mods open passes of their own.
 */
public final class PearlShadows implements NativeShadows
{
    private static final int PUSH_BYTES = 64;
    /* Translucent models need an image each, or one would hide the opaque one behind it. Past this many they share the last */
    private static final int MAX_SOFT_TARGETS = 4;
    private static final RenderPassLayout LAYOUT = RenderPassLayout.simple("IRL CAL shadow tile", GpuFormat.D32_FLOAT);

    private static final String VERT = """
        #version 450
        layout(push_constant) uniform Push
        {
            mat4 uViewProj;
        };
        layout(location = 0) in vec3 aPos;
        #ifdef TEXTURED
        layout(location = 1) in vec2 aUv;
        layout(location = 0) out vec2 vUv;
        #endif
        void main()
        {
            gl_Position = uViewProj * vec4(aPos, 1.0);
        #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
            gl_Position.z = (gl_Position.z + gl_Position.w) * 0.5;
        #endif
        #ifdef TEXTURED
            vUv = aUv;
        #endif
        }
        """;

    private static final String FRAG = """
        #version 450
        #ifdef TEXTURED
        layout(location = 0) in vec2 vUv;
        uniform sampler2D uAtlas;
        #endif
        void main()
        {
        #ifdef TEXTURED
            if (textureLod(uAtlas, vUv, 0.0).a < 0.5)
            {
                discard;
            }
        #endif
        }
        """;

    static final String FULLSCREEN_VERT = """
        #version 450
        void main()
        {
            gl_Position = vec4(vec2((gl_VertexIndex << 1) & 2, gl_VertexIndex & 2) * 2.0 - 1.0, 0.0, 1.0);
        }
        """;

    /* Reversed depth is 0 where nothing was drawn */
    private static final String MERGE_FRAG = "#version 450\n" + ShadowPattern.GLSL + """
        layout(push_constant) uniform Push
        {
            vec4 uOrigin;
        };
        uniform sampler2D uDepth;
        uniform sampler2D uColor;
        void main()
        {
            ivec2 texel = ivec2(gl_FragCoord.xy) - ivec2(uOrigin.xy);
            float depth = texelFetch(uDepth, texel, 0).r;
            if (depth <= 0.0 || (uOrigin.z > 0.0 && irlPattern(texel) >= texelFetch(uColor, texel, 0).a))
            {
                discard;
            }
            gl_FragDepth = 1.0 - depth;
        }
        """;

    private final Int2ObjectOpenHashMap<GpuBuffer> meshes = new Int2ObjectOpenHashMap<>();
    private final Int2ObjectOpenHashMap<List<CasterTarget>> casterTargets = new Int2ObjectOpenHashMap<>();
    /* The solid models of the tile share the first target of its size, and each translucent one takes the next */
    private final List<CasterTarget> casters = new ArrayList<>();
    private final List<Draw> queue = new ArrayList<>();
    private final Map<NativeShadowFilter.Kind, NativeShadowFilter> filters = Map.of(
        NativeShadowFilter.Kind.SPOT_PYRAMID, new PearlSpotPyramid(),
        NativeShadowFilter.Kind.SPOT_MOMENTS, new PearlSpotMoments(),
        NativeShadowFilter.Kind.POINT_PYRAMID, new PearlPointPyramid(),
        NativeShadowFilter.Kind.POINT_MOMENTS, new PearlPointMoments()
    );
    private final PearlShadowTint tint = new PearlShadowTint();
    private int lastMesh;

    private CompiledRenderPipeline solid;
    private CompiledRenderPipeline textured;
    private CompiledRenderPipeline merge;

    private PearlDepthAtlas atlas;
    private boolean toStatic;
    private boolean clear;
    private int x;
    private int y;
    private int size;
    private int[] scissor;
    private boolean soft;

    /** The live depth of an atlas, or null before its first tile. */
    public static GpuTextureView liveDepth(NativeDepthAtlas atlas)
    {
        return ((PearlDepthAtlas) atlas).liveOrNull();
    }

    @Override
    public int maxTextureSize()
    {
        return RenderSystem.getDevice().getDeviceInfo().limits().maxTextureSizeForFormat(GpuFormat.D32_FLOAT);
    }

    @Override
    public NativeDepthAtlas createAtlas(String sampler, ShadowTintRegion tint, int width, int height)
    {
        return new PearlDepthAtlas(sampler, tint, this.tint, width, height);
    }

    @Override
    public int uploadMesh(int mesh, FloatBuffer vertices)
    {
        this.deleteMesh(mesh);
        this.lastMesh += 1;
        this.meshes.put(this.lastMesh, RenderSystem.getDevice().createBuffer(() -> "IRL CAL shadow mesh", GpuBuffer.USAGE_VERTEX, MemoryUtil.memByteBuffer(vertices)));

        return this.lastMesh;
    }

    @Override
    public void deleteMesh(int mesh)
    {
        GpuBuffer buffer = this.meshes.remove(mesh);

        if (buffer != null)
        {
            buffer.close();
        }
    }

    @Override
    public void begin(NativeDepthAtlas atlas, boolean toStatic, int x, int y, int size, boolean clear)
    {
        this.queue.clear();
        this.atlas = (PearlDepthAtlas) atlas;
        this.toStatic = toStatic;
        this.clear = clear;
        this.x = x;
        this.y = y;
        this.size = size;
        this.scissor = null;
        this.casters.clear();
        this.soft = false;
    }

    @Override
    public void scissor(int x, int y, int width, int height)
    {
        this.scissor = new int[] {x, y, width, height};
    }

    @Override
    public void drawMesh(int mesh, int vertices, boolean textured, Matrix4f viewProjection)
    {
        this.queue.add(new Draw(this.meshes.get(mesh), null, vertices, textured, new Matrix4f(viewProjection)));
    }

    @Override
    public void drawTriangles(float[] vertices, int floats, Matrix4f viewProjection)
    {
        this.queue.add(new Draw(null, vertices, floats / 3, false, new Matrix4f(viewProjection)));
    }

    @Override
    public void openCaster(boolean soft)
    {
        this.soft = soft;

        if (this.atlas == null)
        {
            return;
        }

        if (this.casters.isEmpty())
        {
            this.addTarget();
        }

        if (soft && this.casters.size() <= MAX_SOFT_TARGETS)
        {
            this.addTarget();
        }
    }

    private void addTarget()
    {
        List<CasterTarget> pool = this.casterTargets.computeIfAbsent(this.size, (size) -> new ArrayList<>());
        int index = this.casters.size();

        if (index == pool.size())
        {
            pool.add(new CasterTarget(this.size));
        }

        pool.get(index).clear();
        this.casters.add(pool.get(index));
    }

    /** Where other mods draw their models for the open tile, with reversed depth. Null when no tile is open. */
    public CasterTarget casters()
    {
        if (this.atlas == null || this.casters.isEmpty())
        {
            return null;
        }

        return this.casters.get(this.soft ? this.casters.size() - 1 : 0);
    }

    @Override
    public void end()
    {
        try
        {
            if (this.clear || !this.casters.isEmpty() || !this.queue.isEmpty())
            {
                CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

                this.draw(encoder);
                this.tint.draw(encoder, this.atlas.region(), this.toStatic, new int[] {this.x, this.y, this.size, this.size}, this.scissor, this.atlas.size(), this.clear, this.softCasters());
            }
        }
        finally
        {
            this.queue.clear();
            this.atlas = null;
            this.casters.clear();
        }
    }

    private List<CasterTarget> softCasters()
    {
        return this.casters.size() < 2 ? List.of() : this.casters.subList(1, this.casters.size());
    }

    private void draw(CommandEncoder encoder)
    {
        RenderPassDescriptor.Builder descriptor = RenderPassDescriptor.builder(LAYOUT);
        GpuBufferSlice[] vertices = new GpuBufferSlice[this.queue.size()];
        ByteBuffer push = MemoryUtil.memAlloc(PUSH_BYTES);

        try
        {
            for (int i = 0; i < vertices.length; i++)
            {
                Draw draw = this.queue.get(i);

                vertices[i] = draw.mesh != null ? draw.mesh.slice() : upload(encoder, draw);
            }

            this.compile();

            if (this.clear)
            {
                descriptor.withAttachment(this.atlas.view(this.toStatic), 1F);
            }
            else
            {
                descriptor.withAttachment(this.atlas.view(this.toStatic));
            }

            try (RenderPass pass = PearlPipelines.open(encoder, descriptor.build(new RenderPass.RenderArea(this.x, this.y, this.size, this.size))))
            {
                pass.setViewport(this.x, this.y, this.size, this.size);

                if (this.scissor != null)
                {
                    pass.enableScissor(this.scissor[0], this.scissor[1], this.scissor[2], this.scissor[3]);
                }

                for (int i = 0; i < vertices.length; i++)
                {
                    Draw draw = this.queue.get(i);

                    pass.setPipeline(draw.textured ? this.textured : this.solid);

                    if (draw.textured)
                    {
                        pass.setUniform("uAtlas", Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).textureView(), nearest());
                    }

                    push.clear();
                    draw.viewProjection.get(push);
                    pass.pushConstants(push);
                    pass.setVertexBuffer(0, vertices[i]);
                    pass.draw(draw.count, 1, 0, 0);
                }

                for (int i = 0; i < this.casters.size(); i++)
                {
                    push.clear();
                    push.putFloat(this.x).putFloat(this.y).putFloat(i).putFloat(0F).flip();
                    pass.setPipeline(this.merge);
                    pass.setUniform("uDepth", this.casters.get(i).depth(), nearest());
                    pass.setUniform("uColor", this.casters.get(i).color(), nearest());
                    pass.pushConstants(push);
                    pass.draw(3, 1, 0, 0);
                }
            }
        }
        finally
        {
            MemoryUtil.memFree(push);
        }
    }

    private static GpuBufferSlice upload(CommandEncoder encoder, Draw draw)
    {
        ByteBuffer data = MemoryUtil.memAlloc(draw.count * 3 * Float.BYTES);

        try
        {
            data.asFloatBuffer().put(draw.vertices, 0, draw.count * 3);

            return encoder.transientMemory().uploadStaging(data, 16L, GpuBuffer.USAGE_VERTEX);
        }
        finally
        {
            MemoryUtil.memFree(data);
        }
    }

    private static GpuSampler nearest()
    {
        return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
    }

    private void compile()
    {
        if (this.merge != null)
        {
            return;
        }

        this.solid = PearlPipelines.compile(pipeline("shadow/solid", PUSH_BYTES)
            .withVertexBinding(0, VertexFormat.builder(0).addAttribute("aPos", GpuFormat.RGB32_FLOAT).build())
            .build(), LAYOUT, VERT, FRAG);
        this.textured = PearlPipelines.compile(pipeline("shadow/textured", PUSH_BYTES)
            .withVertexBinding(0, VertexFormat.builder(0).addAttribute("aPos", GpuFormat.RGB32_FLOAT).addAttribute("aUv", GpuFormat.RG32_FLOAT).build())
            .withBindGroupLayout(BindGroupLayout.builder().withUniform("uAtlas", UniformType.COMBINED_IMAGE_SAMPLER).build())
            .withShaderDefine("TEXTURED")
            .build(), LAYOUT, VERT, FRAG);
        this.merge = PearlPipelines.compile(pipeline("shadow/merge", 16)
            .withBindGroupLayout(BindGroupLayout.builder().withUniform("uDepth", UniformType.COMBINED_IMAGE_SAMPLER).withUniform("uColor", UniformType.COMBINED_IMAGE_SAMPLER).build())
            .build(), LAYOUT, FULLSCREEN_VERT, MERGE_FRAG);
    }

    /* No culling: the depth test keeps the surface nearest to the light whatever its winding */
    private static RenderPipeline.Builder pipeline(String name, int pushBytes)
    {
        return PearlPipelines.start(name)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withPushConstantSize(pushBytes)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true));
    }

    @Override
    public NativeShadowFilter filter(NativeShadowFilter.Kind kind)
    {
        return this.filters.get(kind);
    }

    @Override
    public void releaseScratch()
    {
        for (List<CasterTarget> pool : this.casterTargets.values())
        {
            pool.forEach(CasterTarget::close);
        }

        this.casterTargets.clear();
        this.tint.release();
    }

    private record Draw(GpuBuffer mesh, float[] vertices, int count, boolean textured, Matrix4f viewProjection)
    {
    }
}
