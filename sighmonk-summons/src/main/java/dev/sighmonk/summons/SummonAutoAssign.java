package dev.sighmonk.summons;

import io.redspace.ironsspellbooks.api.entity.IMagicEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.ProjectileWeaponItem;

/**
 * Picks a mode for every owned summon from its effective DPS and health: the strongest damage
 * dealers attack, the tougher half of the rest guards and the remainder follows. Stop is never
 * picked automatically because no stat expresses "hold this spot".
 */
public final class SummonAutoAssign {
    private static final double NOMINAL_RANGED_DPS = 8.0D;

    public record Result(int attack, int guard, int follow) {
        public int total() {
            return attack + guard + follow;
        }
    }

    public static Result assign(ServerPlayer player) {
        List<Mob> summons = new ArrayList<>(SummonOrderService.rosterSummons(player));
        if (summons.isEmpty()) {
            return new Result(0, 0, 0);
        }
        summons.sort(Comparator.comparingDouble(SummonAutoAssign::dps).reversed()
                .thenComparing(Comparator.comparingDouble(Mob::getMaxHealth).reversed()));

        int attackers = summons.size() == 1
                ? (dps(summons.get(0)) > 0.0D ? 1 : 0)
                : (summons.size() + 1) / 2;
        if (dps(summons.get(0)) <= 0.0D) {
            attackers = 0;
        }
        if (summons.size() >= 2) {
            attackers = Math.min(attackers, summons.size() - 1);
        }

        List<Mob> rest = summons.subList(attackers, summons.size());
        double restHealth = rest.stream().mapToDouble(Mob::getMaxHealth).average().orElse(0.0D);
        Map<UUID, SummonOrder> modes = new HashMap<>();
        int guards = 0;
        int followers = 0;
        for (int index = 0; index < summons.size(); index++) {
            Mob mob = summons.get(index);
            SummonOrder mode;
            if (index < attackers) {
                mode = SummonOrder.AGGRESSIVE;
            } else if (mob.getMaxHealth() >= restHealth) {
                mode = SummonOrder.GUARD;
                guards++;
            } else {
                mode = SummonOrder.FOLLOW;
                followers++;
            }
            modes.put(mob.getUUID(), mode);
        }
        SummonOrderService.apply(summons, mob -> {
            SummonOrder mode = modes.getOrDefault(mob.getUUID(), SummonOrder.FOLLOW);
            SummonRosterMemory.remember(mob, mode);
            return SummonOrderData.forOrder(mode, mob);
        });
        return new Result(attackers, guards, followers);
    }

    static double dps(Mob mob) {
        double damage = mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double speed = mob.getAttribute(Attributes.ATTACK_SPEED) == null
                ? 1.0D
                : mob.getAttributeValue(Attributes.ATTACK_SPEED);
        double dps = damage * speed;
        if (dps <= 0.0D && isRanged(mob)) {
            return NOMINAL_RANGED_DPS;
        }
        return dps;
    }

    private static boolean isRanged(Mob mob) {
        if (mob instanceof RangedAttackMob || mob instanceof IMagicEntity) {
            return true;
        }
        return mob.getMainHandItem().getItem() instanceof ProjectileWeaponItem;
    }

    private SummonAutoAssign() {
    }
}
