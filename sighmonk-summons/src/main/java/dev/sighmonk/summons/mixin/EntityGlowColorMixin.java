package dev.sighmonk.summons.mixin;

import dev.sighmonk.summons.SummonGlowService;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Team;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iron's Spellbooks forces its own glow colour for every active summon before the vanilla team
 * colour is read. Summons that carry one of our order teams return the team colour first.
 */
@Mixin(value = Entity.class, priority = 2000)
public abstract class EntityGlowColorMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void sighmonk$preferSummonTeamColor(CallbackInfoReturnable<Integer> callback) {
        Team team = ((Entity) (Object) this).getTeam();
        if (team == null || !team.getName().startsWith(SummonGlowService.TEAM_PREFIX)) {
            return;
        }
        Integer color = team.getColor().getColor();
        callback.setReturnValue(color == null ? 0xFFFFFF : color);
    }
}
