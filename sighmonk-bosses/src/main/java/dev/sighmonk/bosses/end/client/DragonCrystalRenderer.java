package dev.sighmonk.bosses.end.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.sighmonk.bosses.end.DragonCrystalBlock;
import dev.sighmonk.bosses.end.DragonCrystalBlockEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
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
        int minY = level != null ? level.getMinBuildHeight() : y - 256;
        int maxY = level != null ? level.getMaxBuildHeight() : y + 256;
        float crystalY = 1.15F + 0.6F * bob;
        BlockPos beamTarget = blockEntity.getBeamTarget();

        if (beamTarget != null) {
            renderBeam(poseStack, bufferSource, partialTick, time, blockEntity.getBlockPos(), beamTarget,
                    crystalY, color, packedLight);
            return;
        }

        poseStack.pushPose();
        // One beam covers the whole column. renderBeaconBeam centres it on X and Z
        // itself and takes a negative offset for the part below the block.
        BeaconRenderer.renderBeaconBeam(poseStack, bufferSource, BeaconRenderer.BEAM_LOCATION,
                partialTick, 1.0F, (long) time, minY - y, maxY - minY, color, 0.2F, 0.25F);
        poseStack.popPose();
    }

    /**
     * The vanilla end crystal beam, from the crystal to the block it points at.
     *
     * <p>{@link EnderDragonRenderer#renderCrystalBeams} is reused unchanged - same geometry, same
     * scrolling texture - but it writes fixed white and black vertices and has no colour argument.
     * {@link TintedSource} therefore scales the shade of every vertex with the crystal colour, which
     * tints the beam without touching the vanilla geometry.</p>
     *
     * <p>Vanilla draws the beam from {@code target + (0, 2, 0)} to the crystal centre, so the pose
     * is moved to the target and the crystal is passed two blocks lower.</p>
     */
    private static void renderBeam(PoseStack poseStack, MultiBufferSource bufferSource, float partialTick,
            float time, BlockPos pos, BlockPos target, float crystalY, int color, int packedLight) {
        float dx = (float) (target.getX() - pos.getX());
        float dy = (float) (target.getY() + 0.5D - (pos.getY() + crystalY) + 2.0D);
        float dz = (float) (target.getZ() - pos.getZ());
        poseStack.pushPose();
        poseStack.translate(dx, dy, dz);
        EnderDragonRenderer.renderCrystalBeams(-dx, -dy, -dz, partialTick, (int) time, poseStack,
                new TintedSource(bufferSource, color), packedLight);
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

    private record TintedSource(MultiBufferSource delegate, int color) implements MultiBufferSource {
        @Override
        public VertexConsumer getBuffer(RenderType type) {
            return new TintedConsumer(delegate.getBuffer(type), color);
        }
    }

    private static final class TintedConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final int color;

        private TintedConsumer(VertexConsumer delegate, int color) {
            this.delegate = delegate;
            this.color = color;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            delegate.addVertex(x, y, z);
            return this;
        }

        /**
         * Vanilla passes white for the outer ring and black for the inner one. Scaling the crystal
         * colour by that brightness keeps the beam shape and only replaces the white.
         */
        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            int tint = color;
            float shade = (red + green + blue) / 765.0F;
            delegate.setColor(
                    Math.round(FastColor.ARGB32.red(tint) * shade),
                    Math.round(FastColor.ARGB32.green(tint) * shade),
                    Math.round(FastColor.ARGB32.blue(tint) * shade),
                    255);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            delegate.setNormal(normalX, normalY, normalZ);
            return this;
        }
    }
}
