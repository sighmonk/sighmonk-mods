package dev.sighmonk.end.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;

public final class DragonCrystalRenderTypes {
    private static final RenderType BEAM = createBeam("sighmonk_dragon_beam", false);
    private static final RenderType BEAM_GLOW = createBeam("sighmonk_dragon_beam_glow", true);

    private static final RenderType VANILLA_BEAM =
            RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, false);
    private static final RenderType VANILLA_BEAM_GLOW =
            RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true);

    public static MultiBufferSource beamBuffers(MultiBufferSource buffers) {
        return type -> buffers.getBuffer(type == VANILLA_BEAM_GLOW ? BEAM_GLOW : BEAM);
    }

    private static RenderType createBeam(String name, boolean glow) {
        return RenderType.create(name, DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getRendertypeBeaconBeamShader))
                        .setTextureState(new RenderStateShard.TextureStateShard(BeaconRenderer.BEAM_LOCATION, false, false))
                        .setTransparencyState(glow
                                ? RenderStateShard.TRANSLUCENT_TRANSPARENCY
                                : RenderStateShard.NO_TRANSPARENCY)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                        .createCompositeState(false));
    }

    private DragonCrystalRenderTypes() {
    }
}
