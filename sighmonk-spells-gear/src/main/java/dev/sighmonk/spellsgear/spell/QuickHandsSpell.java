package dev.sighmonk.spellsgear.spell;

import dev.sighmonk.spellsgear.RangedBuff;
import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Firearm burst utility: an in-progress reload completes on the next tick. */
public final class QuickHandsSpell extends AbstractRangedBuffSpell {
    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.EVOCATION_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(45.0D)
            .setAllowCrafting(true)
            .build();

    public QuickHandsSpell() {
        super("quick_hands", CONFIG, CastType.INSTANT, SighmonkSpellsGear.QUICK_HANDS_EFFECT,
                40, 10, 10, 0, 0);
    }

    @Override
    protected List<RangedBuff> buffs(int spellLevel, @Nullable LivingEntity caster) {
        return List.of();
    }

    @Override
    protected int durationTicks(int spellLevel) {
        return 120 + 20 * (spellLevel - 1);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> info = new ArrayList<>(super.getUniqueInfo(spellLevel, caster));
        info.add(Component.translatable("spell.sighmonk_spells_gear.quick_hands.effect"));
        return info;
    }

    @Override
    protected void playFeedback(ServerLevel level, LivingEntity caster) {
        level.sendParticles(ParticleTypes.END_ROD, caster.getX(), caster.getY() + 1.0D,
                caster.getZ(), 12, 0.3D, 0.4D, 0.3D, 0.05D);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.9F, 1.6F);
    }
}
