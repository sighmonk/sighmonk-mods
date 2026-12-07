package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.entity.mobs.SummonedSkeleton;
import io.redspace.ironsspellbooks.entity.mobs.SummonedZombie;
import io.redspace.ironsspellbooks.registries.EntityRegistry;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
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
    public static void guardFormsTightSlot(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(5, 1, 5));
        SummonManager.setOwner(summon, owner);
        SummonOrderData.order(SummonOrder.GUARD, null, 2.5D).write(summon);

        SummonOrderGoal goal = new SummonOrderGoal(summon);
        Vec3 slot = SummonOrderService.guardSlot(summon, owner, 2.5D, List.of(summon), null);
        double distance = Math.sqrt(slot.distanceToSqr(owner.position()));
        helper.assertTrue(distance >= 1.5D && distance <= 3.2D,
                "guard slot is outside the tight formation: " + distance);
        summon.moveTo(slot.x, slot.y, slot.z, 0.0F, 0.0F);
        helper.assertTrue(goal.canUse(), "guard goal did not take control at its slot");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aggressiveTargetsPassiveMob(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(8, 1, 8));
        SummonManager.setOwner(summon, owner);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 3));
        SummonOrderData.order(SummonOrder.AGGRESSIVE, null, 0.0D).write(summon);

        SummonAggressiveTargetGoal goal = new SummonAggressiveTargetGoal(summon);
        helper.assertTrue(goal.canUse(), "aggressive goal ignored a nearby passive mob");
        goal.start();
        helper.assertTrue(summon.getTarget() == cow, "aggressive goal did not focus the cow");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aggressiveIgnoresOwnerAndAllies(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedZombie ally = spawnSummon(helper, new BlockPos(2, 1, 2));
        Mob owner = spawnOwner(helper, new BlockPos(3, 1, 3));
        SummonManager.setOwner(summon, owner);
        SummonManager.setOwner(ally, owner);
        SummonOrderData.order(SummonOrder.AGGRESSIVE, null, 0.0D).write(summon);

        helper.assertFalse(SummonAllies.isValidTarget(owner, summon, owner, 256.0D),
                "aggressive summon considers its owner a target");
        helper.assertFalse(SummonAllies.isValidTarget(ally, summon, owner, 256.0D),
                "aggressive summon considers another summon a target");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void legacyOrdersMigrateToFollow(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        for (String legacy : List.of("attack", "goto", "passive")) {
            CompoundTag tag = new CompoundTag();
            tag.putString("order", legacy);
            summon.getPersistentData().put(SummonOrderData.KEY, tag);
            helper.assertTrue(SummonOrderData.read(summon).order() == SummonOrder.FOLLOW,
                    "legacy order " + legacy + " did not migrate to follow");
        }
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

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void petAllowlistMatchesExactAndWildcard(GameTestHelper helper) {
        net.minecraft.world.entity.animal.Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF,
                new BlockPos(2, 1, 2));
        Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        helper.assertTrue(SummonSources.matchesAllowlist(wolf), "wolf is missing from the pet allowlist");
        helper.assertFalse(SummonSources.matchesAllowlist(zombie), "zombie matched the pet allowlist");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void sourceLabelsDistinguishSummons(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        net.minecraft.world.entity.animal.Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF,
                new BlockPos(2, 1, 2));
        helper.assertTrue(SummonSources.IRONS.equals(SummonSources.sourceLabel(summon)),
                "Iron's summon has the wrong source label");
        helper.assertTrue(SummonSources.PET.equals(SummonSources.sourceLabel(wolf)),
                "vanilla wolf has the wrong source label");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void moddedWolfMatchesVanillaWolfAllowlist(GameTestHelper helper) {
        Mob wolf = spawnCompatMob(helper, "cozys-improved-wolves:improved_wolf", new BlockPos(1, 1, 1));
        if (wolf == null) {
            helper.succeed();
            return;
        }
        helper.assertTrue(SummonSources.matchesAllowlist(wolf),
                "Cozy wolf did not match the minecraft:wolf allowlist entry");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void familiarOwnerResolvesThroughSummoner(GameTestHelper helper) {
        Mob familiar = spawnCompatMob(helper, "alshanex_familiars:mage_pet", new BlockPos(1, 1, 1));
        if (familiar == null) {
            helper.succeed();
            return;
        }
        Mob owner = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 6));
        try {
            Method setter = familiar.getClass().getMethod("setOwnerUUID", UUID.class);
            setter.invoke(familiar, owner.getUUID());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Familiar has no setOwnerUUID method", exception);
        }
        helper.assertTrue(SummonSources.ownerOf(familiar) == owner, "familiar owner was not resolved");
        helper.assertTrue(SummonSources.isControllable(familiar), "familiar is not controllable");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void gatedOrderStartsLocked(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        List<? extends String> previous = SummonConfig.GATED_ORDERS.get();
        SummonConfig.GATED_ORDERS.set(List.of("guard"));
        try {
            helper.assertFalse(SummonUnlocks.isUnlocked(player, "guard"), "gated order started unlocked");
            helper.assertTrue(SummonUnlocks.unlock(player, "guard"), "unlock did not change state");
            helper.assertTrue(SummonUnlocks.isUnlocked(player, "guard"), "unlocked order is still locked");
            helper.assertTrue(SummonUnlocks.lockedFor(player).isEmpty(), "locked list is not empty");
        } finally {
            SummonConfig.GATED_ORDERS.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void braceletGateRequiresItem(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        boolean previous = SummonConfig.REQUIRE_CONTROL_ITEM.get();
        SummonConfig.REQUIRE_CONTROL_ITEM.set(true);
        try {
            helper.assertFalse(ControlItemCheck.canControl(player), "gate allowed control without the item");
            player.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.CONTROL_BRACELET.get()));
            helper.assertTrue(ControlItemCheck.canControl(player), "gate rejected the bracelet");
        } finally {
            SummonConfig.REQUIRE_CONTROL_ITEM.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void smartRolesMapToStances(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonOrderData.read(summon).withRole(SummonRole.ATTACK).write(summon);
        helper.assertTrue(SummonSmartMode.roleOrder(summon).order() == SummonOrder.AGGRESSIVE,
                "attack role did not map to aggressive");
        SummonOrderData.read(summon).withRole(SummonRole.DEFEND).write(summon);
        helper.assertTrue(SummonSmartMode.roleOrder(summon).order() == SummonOrder.GUARD,
                "defend role did not map to guard");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void bulkRolesApplyToEverySummon(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        SummonedZombie first = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedZombie second = spawnSummon(helper, new BlockPos(3, 1, 3));
        SummonManager.setOwner(first, player);
        SummonManager.setOwner(second, player);
        SummonOrderService.invalidate(player);

        SummonRosterService.setAllRoles(player, "attack");
        helper.assertTrue(SummonOrderData.read(first).role() == SummonRole.ATTACK,
                "first summon kept its role");
        helper.assertTrue(SummonOrderData.read(second).role() == SummonRole.ATTACK,
                "second summon kept its role");
        helper.assertTrue(SummonAutoRoles.isManual(first) && SummonAutoRoles.isManual(second),
                "bulk role change did not mark the roles manual");

        SummonSmartMode.setActive(player, true);
        SummonRosterService.setAllRoles(player, "defend");
        helper.assertTrue(SummonOrderData.read(first).order() == SummonOrder.GUARD,
                "first summon did not switch to guard");
        helper.assertTrue(SummonOrderData.read(second).order() == SummonOrder.GUARD,
                "second summon did not switch to guard");
        SummonSmartMode.setActive(player, false);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void rosterDetailReportsOwnedSummonOnly(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonManager.setOwner(summon, player);
        SummonOrderService.invalidate(player);
        SummonOrderData.read(summon).withRole(SummonRole.ATTACK).write(summon);

        SummonDetailPayload detail = SummonRosterService.buildDetail(player, summon.getUUID());
        helper.assertTrue(detail != null, "owned summon has no detail");
        helper.assertTrue(detail.summonId().equals(summon.getUUID()), "detail is for another summon");
        helper.assertTrue("attack".equals(detail.role()), "detail lost the role");
        helper.assertTrue("iron".equals(detail.source()), "detail lost the source");
        helper.assertTrue(detail.health() > 0.0F && detail.maxHealth() > 0.0F, "detail has no health");
        helper.assertTrue(!detail.entityType().isEmpty(), "detail has no entity type");
        helper.assertTrue(SummonRosterService.buildDetail(player, UUID.randomUUID()) == null,
                "detail leaked a summon the player does not own");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void autoRolesClassifyMeleeAndRanged(GameTestHelper helper) {
        SummonedZombie melee = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedSkeleton ranged = spawnSummon(helper, EntityRegistry.SUMMONED_SKELETON.get(),
                new BlockPos(3, 1, 3));
        helper.assertTrue(SummonAutoRoles.classify(melee) == SummonRole.DEFEND,
                "melee summon was not classified as a defender");
        helper.assertTrue(SummonAutoRoles.classify(ranged) == SummonRole.ATTACK,
                "ranged summon was not classified as an attacker");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void autoRolesRespectManualOverride(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonManager.setOwner(summon, player);
        boolean previous = SummonConfig.AUTO_ROLES_ENABLED.get();
        SummonConfig.AUTO_ROLES_ENABLED.set(true);
        try {
            SummonRosterService.setRole(player, summon.getUUID(), "attack");
            helper.assertTrue(SummonAutoRoles.isManual(summon),
                    "roster change did not mark the role manual");
            helper.assertFalse(SummonAutoRoles.applyAll(player),
                    "auto roles changed a manual role");
            helper.assertTrue(SummonOrderData.read(summon).role() == SummonRole.ATTACK,
                    "manual role was overwritten");
            SummonAutoRoles.clearManual(summon);
            helper.assertTrue(SummonAutoRoles.apply(summon),
                    "clearing the override did not reassign the role");
            helper.assertTrue(SummonOrderData.read(summon).role() == SummonRole.DEFEND,
                    "melee summon was not reassigned to defend");
        } finally {
            SummonConfig.AUTO_ROLES_ENABLED.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void followFocusTakesOwnerTarget(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(8, 1, 8));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 1, 4));
        SummonManager.setOwner(summon, owner);
        SummonOrderData.follow().write(summon);
        SummonThreatMemory.clear(owner.getUUID());
        SummonThreatMemory.recordAttack(owner, cow);

        FollowTargetGoal goal = new FollowTargetGoal(summon);
        helper.assertTrue(goal.canUse(), "follow goal ignored the owner's target");
        goal.start();
        helper.assertTrue(summon.getTarget() == cow, "follow goal did not focus the owner's target");

        SummonOrderData.order(SummonOrder.STAY, summon.blockPosition(), 0.0D).write(summon);
        helper.assertFalse(goal.canContinueToUse(), "follow focus survived an order change");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void guardIgnoresPassiveMobWhenRetaliating(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(5, 1, 5));
        helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 1, 6));
        SummonManager.setOwner(summon, owner);
        SummonOrderData.order(SummonOrder.GUARD, null, 2.5D).write(summon);
        SummonThreatMemory.clear(owner.getUUID());
        SummonThreatMemory.clear(summon.getUUID());

        boolean previous = SummonConfig.GUARD_ONLY_RETALIATE.get();
        SummonConfig.GUARD_ONLY_RETALIATE.set(true);
        try {
            SummonGuardTargetGoal goal = new SummonGuardTargetGoal(summon);
            helper.assertFalse(goal.canUse(), "defender attacked a passive mob");
        } finally {
            SummonConfig.GUARD_ONLY_RETALIATE.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void guardRetaliatesAgainstOwnerAttacker(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(5, 1, 5));
        Mob attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(7, 1, 7));
        SummonManager.setOwner(summon, owner);
        SummonOrderData.order(SummonOrder.GUARD, null, 2.5D).write(summon);
        SummonThreatMemory.clear(owner.getUUID());
        SummonThreatMemory.clear(summon.getUUID());
        SummonThreatMemory.recordHurt(owner, attacker);

        boolean previous = SummonConfig.GUARD_ONLY_RETALIATE.get();
        SummonConfig.GUARD_ONLY_RETALIATE.set(true);
        try {
            SummonGuardTargetGoal goal = new SummonGuardTargetGoal(summon);
            helper.assertTrue(goal.canUse(), "defender ignored the mob that hit its owner");
            goal.start();
            helper.assertTrue(summon.getTarget() == attacker, "defender did not target the attacker");
        } finally {
            SummonConfig.GUARD_ONLY_RETALIATE.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void guardProactiveWhenRetaliationDisabled(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(5, 1, 5));
        Mob nearby = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 6));
        SummonManager.setOwner(summon, owner);
        SummonOrderData.order(SummonOrder.GUARD, null, 2.5D).write(summon);
        SummonThreatMemory.clear(owner.getUUID());
        SummonThreatMemory.clear(summon.getUUID());

        boolean previous = SummonConfig.GUARD_ONLY_RETALIATE.get();
        SummonConfig.GUARD_ONLY_RETALIATE.set(false);
        try {
            SummonGuardTargetGoal goal = new SummonGuardTargetGoal(summon);
            helper.assertTrue(goal.canUse(), "proactive guard ignored a nearby mob");
            goal.start();
            helper.assertTrue(summon.getTarget() == nearby, "proactive guard did not target the mob");
        } finally {
            SummonConfig.GUARD_ONLY_RETALIATE.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void glowTeamMatchesOrder(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(3, 1, 3));
        SummonManager.setOwner(summon, owner);
        SummonOrderData.order(SummonOrder.GUARD, null, 2.5D).write(summon);

        SummonGlowService.refresh(summon);
        helper.assertTrue(summon.getTeam() != null && "sighmonk_guard".equals(summon.getTeam().getName()),
                "guard summon is not on the guard team");
        helper.assertTrue(summon.hasGlowingTag(), "guard summon does not glow");

        SummonOrderData.follow().write(summon);
        SummonGlowService.refresh(summon);
        helper.assertTrue(summon.getTeam() == null, "follow order kept the glow team");
        helper.assertFalse(summon.hasGlowingTag(), "follow order kept the glow");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void glowRestoresPreviousTeam(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(3, 1, 3));
        SummonManager.setOwner(summon, owner);
        net.minecraft.world.scores.PlayerTeam original = helper.getLevel().getScoreboard()
                .addPlayerTeam("test_original");
        helper.getLevel().getScoreboard().addPlayerToTeam(summon.getScoreboardName(), original);

        SummonOrderData.order(SummonOrder.STAY, summon.blockPosition(), 0.0D).write(summon);
        SummonGlowService.refresh(summon);
        helper.assertTrue(summon.getTeam() != null && "sighmonk_stay".equals(summon.getTeam().getName()),
                "stay summon is not on the stay team");

        SummonOrderData.follow().write(summon);
        SummonGlowService.refresh(summon);
        helper.assertTrue(summon.getTeam() == original, "previous team was not restored");
        helper.assertFalse(summon.hasGlowingTag(), "glow was not cleared");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void glowDisabledRemovesOutline(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(3, 1, 3));
        SummonManager.setOwner(summon, owner);
        SummonOrderData.order(SummonOrder.AGGRESSIVE, null, 0.0D).write(summon);

        boolean previous = SummonConfig.GLOW_ENABLED.get();
        SummonConfig.GLOW_ENABLED.set(false);
        try {
            SummonGlowService.refresh(summon);
            helper.assertTrue(summon.getTeam() == null, "disabled glow still assigned a team");
            helper.assertFalse(summon.hasGlowingTag(), "disabled glow still set the outline");
        } finally {
            SummonConfig.GLOW_ENABLED.set(previous);
        }
        helper.succeed();
    }

    private static SummonedZombie spawnSummon(GameTestHelper helper, BlockPos relativePos) {
        return spawnSummon(helper, EntityRegistry.SUMMONED_ZOMBIE.get(), relativePos);
    }

    private static <T extends Mob> T spawnSummon(GameTestHelper helper, EntityType<T> type,
            BlockPos relativePos) {
        T summon = type.create(helper.getLevel());
        if (summon == null) {
            throw new IllegalStateException("Could not create " + type);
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

    private static Mob spawnCompatMob(GameTestHelper helper, String id, BlockPos relativePos) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        EntityType<?> type = location == null
                ? null
                : BuiltInRegistries.ENTITY_TYPE.getOptional(location).orElse(null);
        if (type == null) {
            return null;
        }
        Entity entity = type.create(helper.getLevel());
        if (!(entity instanceof Mob mob)) {
            return null;
        }
        BlockPos pos = helper.absolutePos(relativePos);
        mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(mob);
        return mob;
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
