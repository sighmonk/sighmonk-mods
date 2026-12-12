package dev.sighmonk.spellsgear.unlock;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.SkillsAPI;
import net.puffish.skillsmod.api.json.JsonObject;
import net.puffish.skillsmod.api.reward.Reward;
import net.puffish.skillsmod.api.reward.RewardConfigContext;
import net.puffish.skillsmod.api.reward.RewardDisposeContext;
import net.puffish.skillsmod.api.reward.RewardUpdateContext;
import net.puffish.skillsmod.api.util.Problem;
import net.puffish.skillsmod.api.util.Result;

/**
 * Pufferfish Skills reward that unlocks one spell for the player who took the node.
 *
 * <pre>{@code
 * { "type": "sighmonk:spell_unlock",
 *   "data": { "spell": "irons_spellbooks:fireball" } }
 * }</pre>
 *
 * <p>The spell must also be listed in {@code gated_spells}. A lock or a respec forgets only the
 * spells that this reward granted, so another node that unlocks the same spell keeps it usable.
 */
public final class SpellUnlockReward implements Reward {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("sighmonk", "spell_unlock");

    private final String source;
    private final ResourceLocation spell;

    private SpellUnlockReward(String source, ResourceLocation spell) {
        this.source = source;
        this.spell = spell;
    }

    public static void register() {
        SkillsAPI.registerReward(ID, SpellUnlockReward::parse);
    }

    /**
     * Rebuilds the player's unlocks from Pufferfish's saved tree state. Iron's Spells persists the
     * learned set, so without this a spell unlocked by a node that was removed while the player was
     * offline would stay usable.
     */
    public static void refresh(ServerPlayer player) {
        SpellUnlocks.revokeTracked(player);
        SkillsAPI.updateRewards(player, SpellUnlockReward.class);
    }

    @Override
    public void update(RewardUpdateContext context) {
        Optional<AbstractSpell> resolved = resolve(spell);
        if (resolved.isEmpty()) {
            SighmonkSpellsGear.LOGGER.error("Spell unlock '{}' references a missing spell", source);
            return;
        }
        SpellUnlocks.apply(context.getPlayer(), source, resolved.get(), context.getCount());
    }

    @Override
    public void dispose(RewardDisposeContext context) {
        for (ServerPlayer player : context.getServer().getPlayerList().getPlayers()) {
            SpellUnlocks.removeSource(player, source);
        }
    }

    private static Result<SpellUnlockReward, Problem> parse(RewardConfigContext context) {
        return context.getData().andThen(data -> {
            String source = data.getPath().toString();
            return data.getAsObject().andThen(object -> object.noUnused(inner -> parseSpell(inner, source)));
        });
    }

    private static Result<SpellUnlockReward, Problem> parseSpell(JsonObject object, String source) {
        return object.getString("spell").andThen(raw -> {
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id == null) {
                return Result.failure(object.getPath().getObject("spell")
                        .createProblem("Expected a spell id such as irons_spellbooks:fireball"));
            }
            if (SpellRegistry.REGISTRY == null || SpellRegistry.REGISTRY.get(id) == null) {
                SighmonkSpellsGear.LOGGER.error("Spell unlock at {} references unknown spell '{}'", object.getPath(), raw);
                return Result.failure(object.getPath().getObject("spell")
                        .createProblem("Unknown Iron's Spells spell '" + raw + "'"));
            }
            return Result.success(new SpellUnlockReward(source, id));
        });
    }

    private static Optional<AbstractSpell> resolve(ResourceLocation id) {
        if (SpellRegistry.REGISTRY == null) {
            return Optional.empty();
        }
        AbstractSpell spell = SpellRegistry.getSpell(id);
        return spell == SpellRegistry.none() ? Optional.empty() : Optional.of(spell);
    }
}
