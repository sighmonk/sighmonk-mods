package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.api.entity.IMagicEntity;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;

/**
 * Picks a defend or attack role from the data every summon already has. Players can override it
 * from the roster; the override sticks until they run {@code /summons auto}.
 */
public final class SummonAutoRoles {
    private static final String MANUAL_KEY = "sighmonk_summons_manual_role";
    private static final double HIGH_ATTACK_DAMAGE = 8.0D;

    public static boolean isEnabled() {
        return SummonConfig.AUTO_ROLES_ENABLED.get();
    }

    public static void markManual(Mob mob) {
        mob.getPersistentData().putBoolean(MANUAL_KEY, true);
    }

    public static void clearManual(Mob mob) {
        mob.getPersistentData().remove(MANUAL_KEY);
    }

    public static boolean isManual(Mob mob) {
        return mob.getPersistentData().getBoolean(MANUAL_KEY);
    }

    /** Returns true when at least one role changed. */
    public static boolean applyAll(ServerPlayer player) {
        if (!isEnabled()) {
            return false;
        }
        boolean changed = false;
        for (Mob mob : SummonOrderService.ownedSummons(player)) {
            changed |= apply(mob);
        }
        return changed;
    }

    /** Returns true when the role changed. Manual roles are left alone. */
    public static boolean apply(Mob mob) {
        if (!isEnabled() || isManual(mob)) {
            return false;
        }
        SummonOrderData data = SummonOrderData.read(mob);
        SummonRole role = classify(mob);
        if (data.role() == role) {
            return false;
        }
        data.withRole(role).write(mob);
        return true;
    }

    public static SummonRole classify(Mob mob) {
        if (isRanged(mob)) {
            return SummonRole.ATTACK;
        }
        return mob.getAttributeValue(Attributes.ATTACK_DAMAGE) >= HIGH_ATTACK_DAMAGE
                ? SummonRole.ATTACK
                : SummonRole.DEFEND;
    }

    private static boolean isRanged(Mob mob) {
        if (mob instanceof RangedAttackMob || mob instanceof IMagicEntity) {
            return true;
        }
        ItemStack held = mob.getMainHandItem();
        return held.getItem() instanceof ProjectileWeaponItem;
    }

    private SummonAutoRoles() {
    }
}
