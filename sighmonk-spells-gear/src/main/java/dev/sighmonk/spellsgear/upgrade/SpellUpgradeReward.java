package dev.sighmonk.spellsgear.upgrade;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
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
 * Pufferfish Skills reward that grants a single spell value to the player who unlocked the node.
 *
 * <pre>{@code
 * { "type": "sighmonk:spell_upgrade",
 *   "data": { "spell": "irons_spellbooks:burning_dash", "stat": "cooldown",
 *             "value": -0.15, "operation": "multiply_total" } }
 * }</pre>
 *
 * <p>Ranks stack: the configured value is multiplied by the number of unlocked ranks. A lock or a
 * respec calls {@link #dispose}, which removes only this reward's modifier.
 */
public final class SpellUpgradeReward implements Reward {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("sighmonk", "spell_upgrade");

    private final String source;
    private final ResourceLocation spell;
    private final SpellStat stat;
    private final SpellModifierOperation operation;
    private final double value;

    private SpellUpgradeReward(String source, ResourceLocation spell, SpellStat stat,
            SpellModifierOperation operation, double value) {
        this.source = source;
        this.spell = spell;
        this.stat = stat;
        this.operation = operation;
        this.value = value;
    }

    public static void register() {
        SkillsAPI.registerReward(ID, SpellUpgradeReward::parse);
    }

    /**
     * Rebuilds the player's modifiers from Pufferfish's saved tree state. Pufferfish only refreshes
     * its own attribute rewards on join, so persisted values are dropped here and re-applied from
     * the authoritative unlock data, which also clears entries left behind by an offline respec or
     * config edit.
     */
    public static void refresh(ServerPlayer player) {
        SpellUpgrades.clear(player);
        SkillsAPI.updateRewards(player, SpellUpgradeReward.class);
    }

    @Override
    public void update(RewardUpdateContext context) {
        SpellUpgrades.apply(context.getPlayer(), source, spell, stat, operation, value, context.getCount());
    }

    @Override
    public void dispose(RewardDisposeContext context) {
        for (ServerPlayer player : context.getServer().getPlayerList().getPlayers()) {
            SpellUpgrades.removeSource(player, source);
        }
    }

    private static Result<SpellUpgradeReward, Problem> parse(RewardConfigContext context) {
        return context.getData().andThen(data -> {
            String source = data.getPath().toString();
            return data.getAsObject().andThen(object -> object.noUnused(inner -> parseFields(inner, source)));
        });
    }

    private static Result<SpellUpgradeReward, Problem> parseFields(JsonObject object, String source) {
        return parseSpell(object).andThen(spell -> parseStat(object).andThen(stat ->
                parseOperation(object).andThen(operation -> parseValue(object, operation).mapSuccess(value ->
                        new SpellUpgradeReward(source, spell, stat, operation, value)))));
    }

    private static Result<ResourceLocation, Problem> parseSpell(JsonObject object) {
        return object.getString("spell").andThen(raw -> {
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id == null) {
                return Result.failure(object.getPath().getObject("spell")
                        .createProblem("Expected a spell id such as irons_spellbooks:burning_dash"));
            }
            if (SpellRegistry.REGISTRY == null || SpellRegistry.REGISTRY.get(id) == null) {
                SighmonkSpellsGear.LOGGER.error("Spell upgrade at {} references unknown spell '{}'",
                        object.getPath(), raw);
                return Result.failure(object.getPath().getObject("spell")
                        .createProblem("Unknown Iron's Spells spell '" + raw + "'"));
            }
            return Result.success(id);
        });
    }

    private static Result<SpellStat, Problem> parseStat(JsonObject object) {
        return object.getString("stat").andThen(raw -> {
            Optional<SpellStat> stat = SpellStat.byId(raw);
            if (stat.isEmpty()) {
                SighmonkSpellsGear.LOGGER.error("Spell upgrade at {} uses unsupported stat '{}'; supported stats are {}",
                        object.getPath(), raw, SpellStat.ids());
                return Result.failure(object.getPath().getObject("stat")
                        .createProblem("Unsupported spell stat '" + raw + "'. Supported: " + SpellStat.ids()));
            }
            return Result.success(stat.get());
        });
    }

    private static Result<SpellModifierOperation, Problem> parseOperation(JsonObject object) {
        return object.getString("operation").andThen(raw -> {
            Optional<SpellModifierOperation> operation = SpellModifierOperation.byId(raw);
            if (operation.isEmpty()) {
                SighmonkSpellsGear.LOGGER.error("Spell upgrade at {} uses unsupported operation '{}'; supported operations are {}",
                        object.getPath(), raw, SpellModifierOperation.ids());
                return Result.failure(object.getPath().getObject("operation")
                        .createProblem("Unsupported operation '" + raw + "'. Supported: " + SpellModifierOperation.ids()));
            }
            return Result.success(operation.get());
        });
    }

    private static Result<Double, Problem> parseValue(JsonObject object, SpellModifierOperation operation) {
        return object.getDouble("value").andThen(value -> {
            if (!Double.isFinite(value)) {
                return Result.failure(object.getPath().getObject("value")
                        .createProblem("Expected a finite value"));
            }
            if (operation == SpellModifierOperation.MULTIPLY_TOTAL && value <= -1) {
                return Result.failure(object.getPath().getObject("value")
                        .createProblem("multiply_total must be greater than -1 so the value cannot reach zero"));
            }
            return Result.success(value);
        });
    }
}
