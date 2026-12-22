package elgatopro300.irlcal.core.platform;

import java.util.List;

/** Client mixins this OpenGL adapter adds to cal.client.mixins.json. Accessors for the 26.4 OpenGL device, textures and raw cursor position. */
public final class GlMixinSet
{
    public static final List<String> CLIENT = List.of("gl.CalGpuDeviceAccess", "gl.CalGlDeviceAccess", "gl.CalGlTextureAccess", "gl.CalMouseHandlerAccess", "vulkan.VkGlobalsMixin", "vulkan.VkPackBuffersMixin", "vulkan.VkSamplersMixin", "vulkan.VkFeaturesMixin");

    private GlMixinSet()
    {
    }
}
