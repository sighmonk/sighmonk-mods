package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.api.events.SpellSummonEvent;
import io.redspace.ironsspellbooks.entity.mobs.SummonedSkeleton;
import io.redspace.ironsspellbooks.entity.mobs.SummonedZombie;
import io.redspace.ironsspellbooks.registries.EntityRegistry;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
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

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void registriesAndRecipeAreLoaded(GameTestHelper helper) {
        helper.assertTrue(BuiltInRegistries.ITEM.getKey(ModItems.CONTROL_BRACELET.get()).toString()
                        .equals("sighmonk_summons:control_bracelet"),
                "the control bracelet is registered as "
                        + BuiltInRegistries.ITEM.getKey(ModItems.CONTROL_BRACELET.get()));
        helper.assertTrue(BuiltInRegistries.ATTRIBUTE.getKey(ModAttributes.MAX_SUMMONS.get()).toString()
                        .equals("sighmonk_summons:max_summons"),
                "the max_summons attribute is registered as "
                        + BuiltInRegistries.ATTRIBUTE.getKey(ModAttributes.MAX_SUMMONS.get()));
        helper.assertTrue(helper.getLevel().getRecipeManager()
                        .byKey(ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "control_bracelet"))
                        .isPresent(),
                "the control bracelet recipe did not load");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 140)
    public static void stayKeepsPosition(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(2, 1, 2));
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
    public static void aggressiveTargetsPassiveMobOnlyWhenEnabled(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(2, 1, 2));
        SummonManager.setOwner(summon, owner);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 2));
        SummonOrderData.order(SummonOrder.AGGRESSIVE, null, 0.0D).write(summon);
        SummonAggressiveTargetGoal goal = new SummonAggressiveTargetGoal(summon);

        boolean previous = SummonConfig.ATTACK_PASSIVE_MOBS.get();
        try {
            SummonConfig.ATTACK_PASSIVE_MOBS.set(false);
            helper.assertTrue(goal.canUse(), "aggressive goal did not activate");
            goal.start();
            helper.assertTrue(summon.getTarget() == null,
                    "aggressive goal targeted a passive mob while the option was off");

            SummonConfig.ATTACK_PASSIVE_MOBS.set(true);
            goal.start();
            helper.assertTrue(summon.getTarget() == cow,
                    "aggressive goal did not focus the cow when the option was on");
        } finally {
            SummonConfig.ATTACK_PASSIVE_MOBS.set(previous);
        }
        cow.discard();
        summon.discard();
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
    public static void rosterSetOrderAppliesPerSummon(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        SummonedZombie first = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedZombie second = spawnSummon(helper, new BlockPos(1, 1, 2));
        SummonManager.setOwner(first, player);
        SummonManager.setOwner(second, player);
        SummonOrderService.invalidate(player);

        SummonRosterService.setOrder(player, first.getUUID(), "guard");
        SummonRosterService.setOrder(player, second.getUUID(), "aggressive");
        helper.assertTrue(SummonOrderData.read(first).order() == SummonOrder.GUARD,
                "first summon did not switch to guard");
        helper.assertTrue(SummonOrderData.read(second).order() == SummonOrder.AGGRESSIVE,
                "second summon did not switch to attack");

        SummonRosterService.setOrder(player, first.getUUID(), "stay");
        helper.assertTrue(SummonOrderData.read(first).order() == SummonOrder.STAY,
                "stay did not apply");
        helper.assertTrue(SummonOrderData.read(first).anchor() != null,
                "stay lost its anchor");
        first.discard();
        second.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void restoreButtonReappliesRosterModes(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        SummonedZombie first = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedZombie second = spawnSummon(helper, new BlockPos(1, 1, 2));
        SummonManager.setOwner(first, player);
        SummonManager.setOwner(second, player);
        SummonOrderService.invalidate(player);

        SummonRosterService.setOrder(player, first.getUUID(), "guard");
        SummonRosterService.setOrder(player, second.getUUID(), "aggressive");
        SummonOrderService.apply(List.of(first, second),
                mob -> SummonOrderData.forOrder(SummonOrder.FOLLOW, mob));
        SummonRosterService.restoreModes(player);
        helper.assertTrue(SummonOrderData.read(first).order() == SummonOrder.GUARD,
                "restore did not reapply the guard mode");
        helper.assertTrue(SummonOrderData.read(second).order() == SummonOrder.AGGRESSIVE,
                "restore did not reapply the attack mode");
        first.discard();
        second.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void sittingPetIsIgnored(GameTestHelper helper) {
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(1, 1, 1));
        helper.assertFalse(SummonSources.isSitting(wolf), "standing wolf reported as sitting");
        wolf.setOrderedToSit(true);
        wolf.setInSittingPose(true);
        helper.assertTrue(SummonSources.isSitting(wolf), "sitting wolf was not recognised");
        wolf.setOrderedToSit(false);
        wolf.setInSittingPose(false);
        helper.assertFalse(SummonSources.isSitting(wolf), "standing wolf is still treated as sitting");
        wolf.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void smartModeRestoresRosterModes(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        SummonedZombie first = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedZombie second = spawnSummon(helper, new BlockPos(1, 1, 2));
        SummonManager.setOwner(first, player);
        SummonManager.setOwner(second, player);
        SummonOrderService.invalidate(player);

        SummonRosterService.setOrder(player, first.getUUID(), "guard");
        SummonRosterService.setOrder(player, second.getUUID(), "aggressive");
        SummonOrderService.apply(List.of(first, second),
                mob -> SummonOrderData.forOrder(SummonOrder.FOLLOW, mob));
        helper.assertTrue(SummonOrderData.read(first).order() == SummonOrder.FOLLOW,
                "global order did not overwrite the roster mode");

        SummonSmartMode.setActive(player, true);
        helper.assertTrue(SummonOrderData.read(first).order() == SummonOrder.GUARD,
                "smart mode did not restore the guard mode");
        helper.assertTrue(SummonOrderData.read(second).order() == SummonOrder.AGGRESSIVE,
                "smart mode did not restore the attack mode");
        SummonSmartMode.setActive(player, false);
        first.discard();
        second.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void rosterDetailReportsOwnedSummonOnly(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonManager.setOwner(summon, player);
        SummonOrderService.invalidate(player);
        SummonOrderData.forOrder(SummonOrder.AGGRESSIVE, summon).write(summon);

        SummonDetailPayload detail = SummonRosterService.buildDetail(player, summon.getUUID());
        helper.assertTrue(detail != null, "owned summon has no detail");
        helper.assertTrue(detail.summonId().equals(summon.getUUID()), "detail is for another summon");
        helper.assertTrue("aggressive".equals(detail.order()), "detail lost the order");
        helper.assertTrue("iron".equals(detail.source()), "detail lost the source");
        helper.assertTrue(detail.health() > 0.0F && detail.maxHealth() > 0.0F, "detail has no health");
        helper.assertTrue(!detail.entityType().isEmpty(), "detail has no entity type");
        helper.assertTrue(SummonRosterService.buildDetail(player, UUID.randomUUID()) == null,
                "detail leaked a summon the player does not own");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void autoAssignSplitsModes(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        SummonedZombie melee = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedSkeleton ranged = spawnSummon(helper, EntityRegistry.SUMMONED_SKELETON.get(),
                new BlockPos(1, 1, 2));
        SummonManager.setOwner(melee, player);
        SummonManager.setOwner(ranged, player);
        SummonOrderService.invalidate(player);

        SummonAutoAssign.Result result = SummonAutoAssign.assign(player);
        helper.assertTrue(result.total() == 2, "auto assign missed a summon");
        helper.assertTrue(result.attack() == 1, "two summons should split into one attacker");
        helper.assertTrue(SummonOrderData.read(melee).order() == SummonOrder.AGGRESSIVE
                        || SummonOrderData.read(ranged).order() == SummonOrder.AGGRESSIVE,
                "no summon was assigned attack");
        helper.assertTrue(SummonOrderData.read(melee).order() != SummonOrder.AGGRESSIVE
                        || SummonOrderData.read(ranged).order() != SummonOrder.AGGRESSIVE,
                "both summons were assigned attack");

        SummonOrder first = SummonOrderData.read(melee).order();
        SummonAutoAssign.assign(player);
        helper.assertTrue(SummonOrderData.read(melee).order() == first,
                "auto assign is not stable");
        melee.discard();
        ranged.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aggressiveSummonsSpreadTargets(GameTestHelper helper) {
        Mob owner = spawnOwner(helper, new BlockPos(2, 1, 2));
        SummonedZombie first = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedZombie second = spawnSummon(helper, new BlockPos(1, 1, 2));
        SummonManager.setOwner(first, owner);
        SummonManager.setOwner(second, owner);
        SummonOrderData.forOrder(SummonOrder.AGGRESSIVE, first).write(first);
        SummonOrderData.forOrder(SummonOrder.AGGRESSIVE, second).write(second);
        Mob close = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 3));
        Mob far = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 4));
        first.setTarget(null);
        second.setTarget(null);
        SummonOrderService.invalidate(owner);

        LivingEntity firstTarget = SummonOrderService.pickAggressiveTarget(first, owner, 16.0D);
        first.setTarget(firstTarget);
        LivingEntity secondTarget = SummonOrderService.pickAggressiveTarget(second, owner, 16.0D);
        helper.assertTrue(firstTarget == close, "first summon did not take the closest enemy");
        helper.assertTrue(secondTarget == far, "second summon did not spread to the unclaimed enemy");
        close.discard();
        far.discard();
        first.discard();
        second.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aggressiveReachesBeyondOldLeash(GameTestHelper helper) {
        ServerPlayer owner = spawnPlayer(helper, new BlockPos(18, 1, 1));
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonManager.setOwner(summon, owner);
        Mob enemy = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        SummonOrderService.invalidate(owner);

        LivingEntity target = SummonOrderService.pickAggressiveTarget(summon, owner, 10.0D);
        helper.assertTrue(target == enemy,
                "aggressive summon ignored an enemy beyond the old owner leash");
        enemy.discard();
        summon.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aggressiveRetargetsSharedTarget(GameTestHelper helper) {
        Mob owner = spawnOwner(helper, new BlockPos(2, 1, 1));
        SummonedZombie first = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedZombie second = spawnSummon(helper, new BlockPos(1, 1, 2));
        SummonManager.setOwner(first, owner);
        SummonManager.setOwner(second, owner);
        Mob shared = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 3));
        Mob free = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        SummonOrderService.invalidate(owner);

        first.setTarget(shared);
        second.setTarget(shared);
        LivingEntity replacement = SummonOrderService.retargetAggressive(second, owner, 16.0D, shared);
        helper.assertTrue(replacement == free, "summon did not spread to a free enemy");

        second.setTarget(free);
        LivingEntity unchanged = SummonOrderService.retargetAggressive(second, owner, 16.0D, free);
        helper.assertTrue(unchanged == null,
                "summon switched targets without a shared or closer enemy");
        shared.discard();
        free.discard();
        first.discard();
        second.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void followFocusTakesOwnerTarget(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(2, 1, 2));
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
    public static void glowReappliesTeamColor(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob owner = spawnOwner(helper, new BlockPos(3, 1, 3));
        SummonManager.setOwner(summon, owner);
        SummonOrderData.order(SummonOrder.GUARD, null, 2.5D).write(summon);

        Scoreboard scoreboard = helper.getLevel().getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam("sighmonk_guard");
        if (team == null) {
            team = scoreboard.addPlayerTeam("sighmonk_guard");
        }
        team.setColor(ChatFormatting.WHITE);

        SummonGlowService.refresh(summon);
        helper.assertTrue(team.getColor() == ChatFormatting.BLUE,
                "glow colour was not re-applied to an existing team");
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

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void playerGlowSettingOverridesConfig(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        ServerPlayer owner = spawnPlayer(helper, new BlockPos(3, 1, 3));
        SummonManager.setOwner(summon, owner);
        SummonOrderData.order(SummonOrder.GUARD, null, 2.5D).write(summon);
        SummonSettings defaults = SummonPlayerSettings.read(owner);

        SummonPlayerSettings.write(owner, defaults.withGlowMobs(false));
        SummonGlowService.refresh(summon, owner);
        helper.assertTrue(summon.getTeam() == null, "player glow toggle off still assigned a team");
        helper.assertFalse(summon.hasGlowingTag(), "player glow toggle off still set the outline");

        SummonPlayerSettings.write(owner, defaults.withGlowMobs(true));
        SummonGlowService.refresh(summon, owner);
        helper.assertTrue(summon.getTeam() != null, "player glow toggle on did not assign a team");
        helper.assertTrue(summon.hasGlowingTag(), "player glow toggle on did not set the outline");
        summon.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void rosterFilterHidesPetsWhenDisabled(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        Mob pet = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(2, 1, 2));

        helper.assertTrue(SummonOrderService.filterRoster(List.of(summon, pet), true).contains(pet),
                "roster filter hid pets while the option was on");
        List<Mob> filtered = SummonOrderService.filterRoster(List.of(summon, pet), false);
        helper.assertFalse(filtered.contains(pet), "roster filter kept a pet while the option was off");
        helper.assertTrue(filtered.contains(summon), "roster filter dropped an Iron's summon");
        pet.discard();
        summon.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void pvpSettingControlsPlayerTargeting(GameTestHelper helper) {
        SummonedZombie summon = spawnSummon(helper, new BlockPos(1, 1, 1));
        ServerPlayer owner = spawnPlayer(helper, new BlockPos(3, 1, 3));
        ServerPlayer other = spawnPlayer(helper, new BlockPos(5, 1, 5));
        SummonManager.setOwner(summon, owner);
        SummonSettings defaults = SummonPlayerSettings.read(owner);

        SummonPlayerSettings.write(owner, defaults.withPvp(false));
        helper.assertFalse(SummonAllies.isValidTarget(other, summon, owner, Double.MAX_VALUE),
                "PvP off still allowed a player target");
        SummonPlayerSettings.write(owner, defaults.withPvp(true));
        helper.assertTrue(SummonAllies.isValidTarget(other, summon, owner, Double.MAX_VALUE),
                "PvP on did not allow a player target");
        summon.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void summonSoundCategories(GameTestHelper helper) {
        helper.assertTrue(SummonSoundFilter.categoryOf(SoundEvents.ZOMBIE_AMBIENT.getLocation())
                == SummonSoundFilter.Category.IDLE, "zombie ambient is not idle");
        helper.assertTrue(SummonSoundFilter.categoryOf(SoundEvents.WOLF_PANT.getLocation())
                == SummonSoundFilter.Category.IDLE, "wolf pant is not idle");
        helper.assertTrue(SummonSoundFilter.categoryOf(SoundEvents.WOLF_WHINE.getLocation())
                == SummonSoundFilter.Category.IDLE, "wolf whine is not idle");
        helper.assertTrue(SummonSoundFilter.categoryOf(SoundEvents.ZOMBIE_STEP.getLocation())
                == SummonSoundFilter.Category.STEPS, "zombie step is not footsteps");
        helper.assertTrue(SummonSoundFilter.categoryOf(SoundEvents.VEX_CHARGE.getLocation())
                == SummonSoundFilter.Category.ATTACK, "vex charge is not attack");
        helper.assertTrue(SummonSoundFilter.categoryOf(SoundEvents.ZOMBIE_HURT.getLocation())
                == SummonSoundFilter.Category.HURT, "zombie hurt is not damage");
        helper.assertTrue(SummonSoundFilter.categoryOf(SoundEvents.ZOMBIE_DEATH.getLocation())
                == SummonSoundFilter.Category.HURT, "zombie death is not damage");
        helper.assertTrue(SummonSoundFilter.categoryOf(ResourceLocation.parse("minecraft:ambient.cave"))
                == SummonSoundFilter.Category.OTHER, "cave ambience is not other");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void maxSummonsAttributeDefaultsToThree(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        helper.assertTrue(ModAttributes.MAX_SUMMONS.isBound(), "max_summons attribute is not registered");
        helper.assertTrue(SummonLimit.maxFor(player) == 3, "max_summons does not default to 3");
        helper.assertTrue(player.getAttributeValue(ModAttributes.MAX_SUMMONS) == 3.0D,
                "player does not carry the max_summons attribute");

        player.getAttribute(ModAttributes.MAX_SUMMONS).setBaseValue(4.0D);
        helper.assertTrue(SummonLimit.maxFor(player) == 4, "attribute changes do not raise the cap");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void thirdSummonRefusedAtCap(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        player.getAttribute(ModAttributes.MAX_SUMMONS).setBaseValue(2.0D);
        SummonedZombie first = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedZombie second = spawnSummon(helper, new BlockPos(1, 1, 2));
        SummonManager.setOwner(first, player);
        SummonManager.setOwner(second, player);
        SummonOrderService.invalidate(player);
        helper.assertTrue(SummonLimit.activeFor(player) == 2, "cap did not see the two summons");

        SummonedZombie third = EntityRegistry.SUMMONED_ZOMBIE.get().create(helper.getLevel());
        if (third == null) {
            throw new IllegalStateException("Could not create the third summon");
        }
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 3));
        third.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        SummonManager.setOwner(third, player);
        NeoForge.EVENT_BUS.post(new SpellSummonEvent<>(player, third,
                ResourceLocation.parse("irons_spellbooks:summon_vex"), 1));
        helper.getLevel().addFreshEntity(third);

        helper.assertTrue(helper.getLevel().getEntity(third.getUUID()) == null,
                "third summon was added above the cap");
        helper.assertFalse(SummonManager.getSummons(player).contains(third.getUUID()),
                "refused summon stayed registered with the owner");
        helper.assertTrue(SummonLimit.activeFor(player) == 2, "refused summon counted toward the cap");
        String message = SummonLimit.refusalMessage(2, 2).getString();
        helper.assertTrue(message.contains("2/2"), "refusal message does not name the cap: " + message);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void petsNeverCountTowardSummonCap(GameTestHelper helper) {
        ServerPlayer player = spawnPlayer(helper, new BlockPos(2, 1, 2));
        player.getAttribute(ModAttributes.MAX_SUMMONS).setBaseValue(2.0D);
        SummonedZombie first = spawnSummon(helper, new BlockPos(1, 1, 1));
        SummonedZombie second = spawnSummon(helper, new BlockPos(1, 1, 2));
        SummonManager.setOwner(first, player);
        SummonManager.setOwner(second, player);

        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(3, 1, 1));
        wolf.setTame(true, false);
        wolf.setOwnerUUID(player.getUUID());
        SummonManager.setOwner(wolf, player);
        Mob familiar = spawnCompatMob(helper, "alshanex_familiars:mage_pet", new BlockPos(3, 1, 2));
        if (familiar != null) {
            SummonManager.setOwner(familiar, player);
        }
        Mob minion = spawnCompatMob(helper, "born_in_chaos_v1:controlled_baby_skeleton",
                new BlockPos(3, 1, 3));
        if (minion != null) {
            SummonManager.setOwner(minion, player);
        }

        boolean previous = SummonConfig.CONTROL_ALL_OWNED_PETS.get();
        SummonConfig.CONTROL_ALL_OWNED_PETS.set(true);
        try {
            helper.assertTrue(SummonLimit.activeFor(player) == 2,
                    "pets counted toward the summon cap");
            helper.assertFalse(SummonLimit.allowNewSummon(player, null),
                    "the cap stopped seeing the two Iron's summons");
        } finally {
            SummonConfig.CONTROL_ALL_OWNED_PETS.set(previous);
        }
        helper.assertFalse(SummonLimit.isIronSummon(wolf), "tamed wolf counted as an Iron's summon");
        if (familiar != null) {
            helper.assertFalse(SummonLimit.isIronSummon(familiar),
                    "Alshanex familiar counted as an Iron's summon");
        }
        if (minion != null) {
            helper.assertFalse(SummonLimit.isIronSummon(minion),
                    "Born in Chaos minion counted as an Iron's summon");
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
