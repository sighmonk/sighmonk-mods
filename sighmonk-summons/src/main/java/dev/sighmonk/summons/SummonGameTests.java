package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.entity.mobs.SummonedZombie;
import io.redspace.ironsspellbooks.registries.EntityRegistry;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SighmonkSummons.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SighmonkSummons.MOD_ID)
public final class SummonGameTests {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(SummonGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 140)
    public static void stayKeepsPosition(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(8, 1, 8));
        SummonManager.setOwner(summon, owner);
        BlockPos anchor = summon.blockPosition();
        SummonOrderData.order(SummonOrder.STAY, anchor, 0.0D).write(summon);

        helper.runAtTickTime(60, () -> {
            helper.assertTrue(summon.distanceToSqr(Vec3.atCenterOf(anchor)) < 4.0D,
                    "summon left its stay anchor");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void guardFormsRing(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(5, 1, 5));
        SummonManager.setOwner(summon, owner);
        SummonOrderData.order(SummonOrder.GUARD, null, 3.0D).write(summon);

        SummonOrderGoal goal = new SummonOrderGoal(summon);
        Vec3 slot = SummonOrderService.guardSlot(summon, owner, 3.0D, java.util.List.of(summon));
        helper.assertTrue(Math.abs(slot.distanceTo(owner.position()) - 3.0D) < 0.01D,
                "guard slot is not on the configured ring");
        summon.moveTo(slot.x, slot.y, slot.z, 0.0F, 0.0F);
        helper.assertTrue(goal.canUse(), "guard goal did not take control at its slot");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void attackFocusesAndReverts(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(8, 1, 8));
        SummonManager.setOwner(summon, owner);
        Mob target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        SummonOrderData.read(summon).asAttack(target.getUUID()).write(summon);

        SummonAttackTargetGoal goal = new SummonAttackTargetGoal(summon);
        helper.assertTrue(goal.canUse(), "attack goal rejected the ordered target");
        goal.start();
        helper.assertTrue(summon.getTarget() == target, "attack goal did not focus the target");

        target.discard();
        helper.assertFalse(goal.canUse(), "attack goal kept a removed target");
        helper.assertTrue(SummonOrderData.read(summon).order() == SummonOrder.FOLLOW,
                "order did not revert after the target was removed");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void passiveRejectsTargets(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(8, 1, 8));
        SummonManager.setOwner(summon, owner);
        Mob target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        SummonOrderData.order(SummonOrder.PASSIVE, null, 0.0D).write(summon);

        helper.runAtTickTime(2, () -> {
            summon.setTarget(target);
            helper.assertTrue(summon.getTarget() == null, "passive summon accepted a target");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void gotoArrivesAndStays(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(8, 1, 8));
        SummonManager.setOwner(summon, owner);
        BlockPos destination = helper.absolutePos(new BlockPos(6, 1, 6));
        SummonOrderData.order(SummonOrder.GOTO, destination, 0.0D).write(summon);

        summon.moveTo(destination.getX() + 0.5D, destination.getY(), destination.getZ() + 0.5D, 0.0F, 0.0F);
        new SummonOrderGoal(summon).tick();
        helper.assertTrue(SummonOrderData.read(summon).order() == SummonOrder.STAY,
                "goto did not settle into stay on arrival");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void recallBringsSummonsBack(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        ServerPlayer owner = spawnPlayer(helper, new BlockPos(5, 1, 5));
        SummonManager.setOwner(summon, owner);

        SummonOrderService.RecallResult result = SummonOrderService.recall(owner);
        helper.assertTrue(result.recalled() == 1, "recall did not move the summon");
        helper.assertTrue(summon.distanceToSqr(owner) < 9.0D, "summon is not next to the owner");
        helper.assertTrue(SummonOrderService.recall(owner).cooldownTicksRemaining() > 0,
                "recall cooldown was not applied");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void summonedWardenDarknessBlocked(GameTestHelper helper) {
        Mob owner = spawnOwner(helper, new BlockPos(4, 1, 4));
        Mob victim = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 6));
        Warden warden = EntityType.WARDEN.create(helper.getLevel());
        if (warden == null) {
            throw new IllegalStateException("Could not create a warden");
        }
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        warden.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(warden);
        SummonManager.setOwner(warden, owner);

        MobEffectEvent.Applicable summoned = new MobEffectEvent.Applicable(victim,
                new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false), warden);
        NeoForge.EVENT_BUS.post(summoned);
        helper.assertTrue(summoned.getResult() == MobEffectEvent.Applicable.Result.DO_NOT_APPLY,
                "summoned warden darkness was not blocked");

        Warden wildWarden = EntityType.WARDEN.create(helper.getLevel());
        if (wildWarden == null) {
            throw new IllegalStateException("Could not create a wild warden");
        }
        MobEffectEvent.Applicable wild = new MobEffectEvent.Applicable(victim,
                new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false), wildWarden);
        NeoForge.EVENT_BUS.post(wild);
        helper.assertTrue(wild.getResult() != MobEffectEvent.Applicable.Result.DO_NOT_APPLY,
                "wild warden darkness was blocked");
        helper.succeed();
    }

    private static SummonedZombie spawnSummon(GameTestHelper helper, BlockPos relativePos) {
        SummonedZombie summon = EntityRegistry.SUMMONED_ZOMBIE.get().create(helper.getLevel());
        if (summon == null) {
            throw new IllegalStateException("Could not create a summoned zombie");
        }
        BlockPos pos = helper.absolutePos(relativePos);
        summon.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(summon);
        SummonGoals.ensure(summon);
        return summon;
    }

    private static Mob spawnOwner(GameTestHelper helper, BlockPos relativePos) {
        return helper.spawnWithNoFreeWill(EntityType.ZOMBIE, relativePos);
    }

    private static ServerPlayer spawnPlayer(GameTestHelper helper, BlockPos relativePos) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer owner = new ServerPlayer(server, helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "test-mock-player"), ClientInformation.createDefault());
        BlockPos pos = helper.absolutePos(relativePos);
        owner.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        return owner;
    }

    private SummonGameTests() {
    }
}
