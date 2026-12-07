package dev.sighmonk.summons;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class SummonRosterService {
    private static final int MAX_ENTRIES = 24;

    public static void send(ServerPlayer player) {
        if (player.connection == null) {
            return;
        }
        PacketDistributor.sendToPlayer(player, build(player));
    }

    public static SummonRosterPayload build(ServerPlayer player) {
        List<SummonRosterPayload.Entry> entries = SummonOrderService.ownedSummons(player).stream()
                .limit(MAX_ENTRIES)
                .map(mob -> new SummonRosterPayload.Entry(
                        mob.getUUID(),
                        mob.getDisplayName().getString(),
                        SummonOrderData.read(mob).role().id(),
                        SummonSources.sourceLabel(mob)))
                .toList();
        return new SummonRosterPayload(entries);
    }

    public static void sendDetail(ServerPlayer player, UUID summonId) {
        SummonDetailPayload payload = buildDetail(player, summonId);
        if (payload != null) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /** Returns null unless the summon is one of the player's own, so ownership stays enforced. */
    public static @Nullable SummonDetailPayload buildDetail(ServerPlayer player, UUID summonId) {
        Mob target = SummonOrderService.ownedSummons(player).stream()
                .filter(mob -> mob.getUUID().equals(summonId))
                .findFirst()
                .orElse(null);
        if (target == null) {
            return null;
        }
        SummonOrderData data = SummonOrderData.read(target);
        boolean hasAttackDamage = target.getAttribute(Attributes.ATTACK_DAMAGE) != null;
        ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        return new SummonDetailPayload(
                target.getUUID(),
                target.getDisplayName().getString(),
                SummonSources.sourceLabel(target),
                data.order().id(),
                data.role().id(),
                typeId == null ? "" : typeId.toString(),
                target.getHealth(),
                target.getMaxHealth(),
                hasAttackDamage ? (float) target.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0.0F,
                (float) target.getAttributeValue(Attributes.ARMOR),
                target.getAttributeValue(Attributes.MOVEMENT_SPEED),
                hasAttackDamage);
    }

    public static void setRole(ServerPlayer player, UUID summonId, String roleId) {
        SummonRole role = SummonRole.byId(roleId).orElse(null);
        if (role == null) {
            return;
        }
        Mob target = SummonOrderService.ownedSummons(player).stream()
                .filter(mob -> mob.getUUID().equals(summonId))
                .findFirst()
                .orElse(null);
        if (target == null) {
            return;
        }
        SummonAutoRoles.markManual(target);
        SummonOrderData.read(target).withRole(role).write(target);
        if (SummonSmartMode.isActive(player)) {
            SummonSmartMode.applyRole(player, target);
        }
        send(player);
        SummonStateService.send(player);
    }

    public static void setAllRoles(ServerPlayer player, String roleId) {
        SummonRole role = SummonRole.byId(roleId).orElse(null);
        if (role == null) {
            return;
        }
        List<Mob> summons = SummonOrderService.ownedSummons(player);
        for (Mob mob : summons) {
            SummonAutoRoles.markManual(mob);
            SummonOrderData.read(mob).withRole(role).write(mob);
        }
        if (SummonSmartMode.isActive(player)) {
            SummonSmartMode.applyAll(player);
        }
        send(player);
        SummonStateService.send(player);
        if (player.connection != null) {
            player.displayClientMessage(Component.translatable("message.sighmonk_summons.roles_set",
                    summons.size(),
                    Component.translatable("screen.sighmonk_summons.roster." + role.id())), true);
        }
    }

    private SummonRosterService() {
    }
}
