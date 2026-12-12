package dev.sighmonk.tokens;

import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.puffish.skillsmod.api.Category;
import net.puffish.skillsmod.api.SkillsAPI;

/** Server-side rules for eligibility and spending. The client result of all of this is only cosmetic. */
public final class TokenCategories {
    public static List<CategoryRow> rows(ServerPlayer player, TokenType type) {
        return SkillsAPI.streamCategories()
                .filter(category -> isEligible(player, type, category.getId()))
                .map(category -> new CategoryRow(
                        category.getId(),
                        category.getPointsLeft(player),
                        room(player, category)))
                .toList();
    }

    /**
     * How many more points still fit under the category limit, or -1 when the limit is
     * unknown. This is not {@link Category#getPointsLeft}: that answers "points I can still
     * spend", which is zero for a player who spent their starting point but has the rest of
     * the tree left to buy.
     */
    public static int room(ServerPlayer player, Category category) {
        int limit = TokenLimits.limit(category.getId());
        if (limit < 0) {
            return -1;
        }
        return Math.max(0, limit - category.getPointsTotal(player));
    }

    public static boolean isEligible(Player player, TokenType type, ResourceLocation id) {
        return isEligible(player.getTags(), type, id);
    }

    static boolean isEligible(Set<String> tags, TokenType type, ResourceLocation id) {
        return isEligible(TokenConfig.get(), tags, type, id);
    }

    /**
     * Rule table form so it stays testable against the shipped defaults: {@code hidden} blocks both
     * token types, the {@code dragon_token_listed} trees are reachable by a dragon token alone, and
     * everything else by a skill token alone.
     */
    static boolean isEligible(TokenConfig config, Set<String> tags, TokenType type, ResourceLocation id) {
        if (config.hidden().contains(id)) {
            return false;
        }
        boolean dragonOnly = config.dragonTokenListed().contains(id);
        if (type == TokenType.DRAGON) {
            return dragonOnly;
        }
        if (dragonOnly) {
            return false;
        }
        if (config.alwaysListed().contains(id)) {
            return true;
        }
        String path = id.getPath();
        for (String template : config.tagTemplates()) {
            if (tags.contains(template.replace("%s", path))) {
                return true;
            }
        }
        return false;
    }

    /** The token type in the given hand, or {@code null} when that hand holds no token. */
    public static TokenType heldType(Player player, InteractionHand hand) {
        return typeOf(player.getItemInHand(hand));
    }

    public static TokenType typeOf(ItemStack stack) {
        if (stack.is(ModItems.DRAGON_TOKEN.get())) {
            return TokenType.DRAGON;
        }
        if (stack.is(ModItems.SKILL_TOKEN.get())) {
            return TokenType.SKILL;
        }
        return null;
    }

    public static int heldTokens(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return typeOf(stack) == null ? 0 : stack.getCount();
    }

    /** Adds as many points as the tree still has room for and returns how many were spent. */
    public static int allocate(ServerPlayer player, InteractionHand hand, ResourceLocation categoryId,
                               int amount) {
        if (hand == null || amount < 1) {
            return 0;
        }
        ItemStack stack = player.getItemInHand(hand);
        TokenType type = typeOf(stack);
        if (type == null) {
            return 0;
        }
        if (!isEligible(player, type, categoryId)) {
            return 0;
        }
        Category category = SkillsAPI.getCategory(categoryId).orElse(null);
        if (category == null) {
            return 0;
        }
        boolean creative = player.isCreative();
        int available = creative ? amount : Math.min(amount, stack.getCount());
        int room = room(player, category);
        int absorbed = room < 0 ? available : Math.min(available, room);
        if (absorbed < 1 || !absorbs(category, player)) {
            return 0;
        }
        category.addPoints(player, SighmonkTokens.POINTS_SOURCE, absorbed);
        if (!creative) {
            stack.shrink(absorbed);
        }
        return absorbed;
    }

    /**
     * Last check before points are handed out: a silent point that does not raise
     * {@link Category#getPointsLeft} means the tree is at its limit.
     */
    private static boolean absorbs(Category category, ServerPlayer player) {
        int before = category.getPointsLeft(player);
        category.addPointsSilently(player, SighmonkTokens.POINTS_SOURCE, 1);
        int after = category.getPointsLeft(player);
        category.addPointsSilently(player, SighmonkTokens.POINTS_SOURCE, -1);
        return after > before;
    }

    private TokenCategories() {
    }
}
