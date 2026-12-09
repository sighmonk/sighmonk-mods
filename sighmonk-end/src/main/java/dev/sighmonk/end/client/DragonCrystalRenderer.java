package dev.sighmonk.end.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.sighmonk.end.DragonCrystalBlock;
import dev.sighmonk.end.DragonCrystalBlockEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class DragonCrystalRenderer implements BlockEntityRenderer<DragonCrystalBlockEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/end_crystal/end_crystal.png");
    private static final float SIN_45 = (float) Math.sin(Math.PI / 4.0D);

    private final ModelPart glass;
    private final ModelPart cube;
    private final ModelPart base;

    public DragonCrystalRenderer(BlockEntityRendererProvider.Context context) {
        ModelPart root = context.bakeLayer(ModelLayers.END_CRYSTAL);
        this.glass = root.getChild("glass");
        this.cube = root.getChild("cube");
        this.base = root.getChild("base");
    }

    @Override
    public void render(DragonCrystalBlockEntity blockEntity, float partialTick, PoseStack poseStack,
            MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof DragonCrystalBlock crystal)) {
            return;
        }

        Level level = blockEntity.getLevel();
        float time = (level != null ? level.getGameTime() : 0L) + partialTick;
        float bob = Mth.sin(time * 0.2F) / 2.0F + 0.5F;
        bob = (bob * bob + bob) * 0.4F - 1.4F;
        float spin = time * 3.0F;
        int color = crystal.color().tint();

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        poseStack.pushPose();
        poseStack.translate(0.5F, -0.05F, 0.5F);
        poseStack.scale(0.6F, 0.6F, 0.6F);
        poseStack.scale(2.0F, 2.0F, 2.0F);
        poseStack.translate(0.0F, -0.5F, 0.0F);
        base.render(poseStack, consumer, packedLight, packedOverlay, color);
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.translate(0.0F, 1.5F + bob / 2.0F, 0.0F);
        poseStack.mulPose(new Quaternionf().setAngleAxis((float) Math.PI / 3.0F, SIN_45, 0.0F, SIN_45));
        glass.render(poseStack, consumer, packedLight, packedOverlay, color);
        poseStack.scale(0.875F, 0.875F, 0.875F);
        poseStack.mulPose(new Quaternionf().setAngleAxis((float) Math.PI / 3.0F, SIN_45, 0.0F, SIN_45));
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        glass.render(poseStack, consumer, packedLight, packedOverlay, color);
        poseStack.scale(0.875F, 0.875F, 0.875F);
        poseStack.mulPose(new Quaternionf().setAngleAxis((float) Math.PI / 3.0F, SIN_45, 0.0F, SIN_45));
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        cube.render(poseStack, consumer, packedLight, packedOverlay, color);
        poseStack.popPose();

        int y = blockEntity.getBlockPos().getY();
        int upHeight = level != null ? Math.max(1, level.getMaxBuildHeight() - y) : 256;
        int downHeight = level != null ? Math.max(0, y - level.getMinBuildHeight()) : 0;
        MultiBufferSource beams = DragonCrystalRenderTypes.beamBuffers(bufferSource);

        poseStack.pushPose();
        // renderBeaconBeam applies the (0.5, 0, 0.5) XZ centring itself; adding it
        // here again puts the beam on the block corner instead of the centre.
        poseStack.translate(0.0F, 0.5F, 0.0F);
        BeaconRenderer.renderBeaconBeam(poseStack, beams, BeaconRenderer.BEAM_LOCATION,
                partialTick, 1.0F, (long) time, 0, upHeight, color, 0.2F, 0.25F);
        if (downHeight > 0) {
            BeaconRenderer.renderBeaconBeam(poseStack, beams, BeaconRenderer.BEAM_LOCATION,
                    partialTick, 1.0F, (long) time, -downHeight, downHeight, color, 0.2F, 0.25F);
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(DragonCrystalBlockEntity blockEntity) {
        return true;
    }

    @Override
    public boolean shouldRender(DragonCrystalBlockEntity blockEntity, Vec3 cameraPos) {
        return Vec3.atCenterOf(blockEntity.getBlockPos()).multiply(1.0D, 0.0D, 1.0D)
                .closerThan(cameraPos.multiply(1.0D, 0.0D, 1.0D), getViewDistance());
    }

    @Override
    public AABB getRenderBoundingBox(DragonCrystalBlockEntity blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();
        Level level = blockEntity.getLevel();
        double minY = level != null ? level.getMinBuildHeight() : pos.getY() - 256;
        double maxY = level != null ? level.getMaxBuildHeight() : pos.getY() + 256;
        return new AABB(pos.getX(), minY, pos.getZ(), pos.getX() + 1.0D, maxY, pos.getZ() + 1.0D);
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
