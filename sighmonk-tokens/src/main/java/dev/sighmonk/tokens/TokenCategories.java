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
    public static List<CategoryRow> rows(ServerPlayer player) {
        return SkillsAPI.streamCategories()
                .filter(category -> isEligible(player, category.getId()))
                .map(category -> new CategoryRow(category.getId(), category.getPointsLeft(player)))
                .toList();
    }

    public static boolean isEligible(Player player, ResourceLocation id) {
        return isEligible(player.getTags(), id);
    }

    /** Tag-only form of {@link #isEligible(Player, ResourceLocation)} so the rule table stays testable. */
    public static boolean isEligible(Set<String> tags, ResourceLocation id) {
        TokenConfig config = TokenConfig.get();
        if (config.hidden().contains(id)) {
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

    public static int heldTokens(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return stack.is(ModItems.SKILL_TOKEN.get()) ? stack.getCount() : 0;
    }

    public static boolean allocate(ServerPlayer player, InteractionHand hand, ResourceLocation categoryId,
                                   int amount) {
        if (hand == null || amount < 1) {
            return false;
        }
        if (!isEligible(player, categoryId)) {
            return false;
        }
        Category category = SkillsAPI.getCategory(categoryId).orElse(null);
        if (category == null || amount > category.getPointsLeft(player)) {
            return false;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModItems.SKILL_TOKEN.get())) {
            return false;
        }
        boolean creative = player.isCreative();
        if (!creative && stack.getCount() < amount) {
            return false;
        }
        category.addPoints(player, SighmonkTokens.POINTS_SOURCE, amount);
        if (!creative) {
            stack.shrink(amount);
        }
        return true;
    }

    private TokenCategories() {
    }
}
