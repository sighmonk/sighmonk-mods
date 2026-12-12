package dev.sighmonk.spellsgear.gear.unlock;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.puffish.skillsmod.api.SkillsAPI;
import net.puffish.skillsmod.api.json.JsonObject;
import net.puffish.skillsmod.api.reward.Reward;
import net.puffish.skillsmod.api.reward.RewardConfigContext;
import net.puffish.skillsmod.api.reward.RewardDisposeContext;
import net.puffish.skillsmod.api.reward.RewardUpdateContext;
import net.puffish.skillsmod.api.util.Problem;
import net.puffish.skillsmod.api.util.Result;

/**
 * Pufferfish Skills reward that hands out an item once, when the node is first taken.
 *
 * <pre>{@code
 * { "type": "sighmonk:item_unlock",
 *   "data": { "item": "sighmonk_spells_gear:juggernaut_grimoire", "count": 1 } }
 * }</pre>
 *
 * <p>The reward is idempotent: Pufferfish re-evaluates rewards on login and config reload, but the
 * grant is persisted in {@link ItemUnlocks}, so the item is given only on the locked-to-unlocked
 * transition. Locking the node removes one copy again.
 */
public final class ItemUnlockReward implements Reward {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("sighmonk", "item_unlock");

    private final String source;
    private final Item item;
    private final int amount;

    private ItemUnlockReward(String source, Item item, int amount) {
        this.source = source;
        this.item = item;
        this.amount = amount;
    }

    public static void register() {
        SkillsAPI.registerReward(ID, ItemUnlockReward::parse);
    }

    @Override
    public void update(RewardUpdateContext context) {
        ItemUnlocks.apply(context.getPlayer(), source, item, amount, context.getCount() > 0);
    }

    /**
     * Keeps the persisted grants on dispose. Pufferfish disposes every reward on shutdown and on a
     * config reload; clearing the grants there would duplicate the item when the reward is rebuilt.
     */
    @Override
    public void dispose(RewardDisposeContext context) {
    }

    private static Result<ItemUnlockReward, Problem> parse(RewardConfigContext context) {
        return context.getData().andThen(data -> {
            String source = data.getPath().toString();
            return data.getAsObject().andThen(object -> object.noUnused(inner -> parseItem(inner, source)));
        });
    }

    private static Result<ItemUnlockReward, Problem> parseItem(JsonObject object, String source) {
        return object.getString("item").andThen(raw -> {
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
                SighmonkSpellsGear.LOGGER.error("Item unlock at {} references unknown item '{}'",
                        object.getPath(), raw);
                return Result.failure(object.getPath().getObject("item")
                        .createProblem("Unknown item '" + raw + "'"));
            }
            return parseAmount(object, source, BuiltInRegistries.ITEM.get(id));
        });
    }

    private static Result<ItemUnlockReward, Problem> parseAmount(JsonObject object, String source,
                                                                 Item item) {
        var countElement = object.get("count").getSuccess();
        if (countElement.isEmpty()) {
            return Result.success(new ItemUnlockReward(source, item, 1));
        }
        Result<Integer, Problem> parsed = countElement.get().getAsInt();
        if (parsed.getFailure().isPresent()) {
            return Result.failure(parsed.getFailure().get());
        }
        int amount = parsed.getSuccess().orElseThrow();
        if (amount < 1 || amount > 64) {
            return Result.failure(object.getPath().getObject("count")
                    .createProblem("count must be between 1 and 64"));
        }
        return Result.success(new ItemUnlockReward(source, item, amount));
    }
}
