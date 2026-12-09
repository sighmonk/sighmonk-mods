package dev.sighmonk.bosses;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class ApocalypseBoss extends Monster implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected ApocalypseBoss(EntityType<? extends ApocalypseBoss> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public abstract BossArchetype archetype();

    public String bossId() {
        return archetype().id();
    }

    public String animationPath(String clip) {
        return "animation." + SighmonkBosses.MOD_ID + "." + bossId() + "." + clip;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state ->
                state.setAndContinue(RawAnimation.begin()
                        .thenLoop(animationPath(state.isMoving() ? "walk" : "idle")))));
        controllers.add(new AnimationController<>(this, "action", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", RawAnimation.begin().thenPlay(animationPath("attack"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    protected void playAttackAnimation() {
        triggerAnim("action", "attack");
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        playAttackAnimation();
        return super.doHurtTarget(target);
    }
}
