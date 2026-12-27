package dev.sighmonk.core;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.Category;
import net.puffish.skillsmod.api.SkillsAPI;

final class SkillsReset {
    static int resetAll(ServerPlayer player) {
        List<Category> categories = SkillsAPI.streamCategories().toList();
        for (Category category : categories) {
            category.resetSkills(player);
        }
        return categories.size();
    }

    static List<String> loadedIds() {
        return SkillsAPI.streamCategories()
                .map(category -> category.getId().toString())
                .sorted()
                .toList();
    }

    private SkillsReset() {
    }
}
