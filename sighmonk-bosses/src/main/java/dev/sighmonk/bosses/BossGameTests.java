package dev.sighmonk.bosses;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sighmonk.bosses.end.phases.DragonAttackSpec;
import dev.sighmonk.bosses.end.phases.DragonAttackType;
import dev.sighmonk.bosses.end.phases.DragonPhaseSpec;
import dev.sighmonk.bosses.end.phases.DragonPhaseTable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredItem;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

@GameTestHolder(SighmonkBosses.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SighmonkBosses.MOD_ID)
public final class BossGameTests {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(BossGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void bossesSpawnWithAttributes(GameTestHelper helper) {
        assertBoss(helper, ModEntities.GREEN_BOSS.get(), 1, 1, 1, 220.0D);
        assertBoss(helper, ModEntities.BLUE_BOSS.get(), 5, 1, 1, 160.0D);
        assertBoss(helper, ModEntities.RED_BOSS.get(), 1, 1, 5, 150.0D);
        assertBoss(helper, ModEntities.PURPLE_BOSS.get(), 5, 1, 5, 180.0D);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void bossAssetsMatchTheModelPaths(GameTestHelper helper) {
        for (BossArchetype archetype : BossArchetype.values()) {
            String id = archetype.id();
            String geoPath = "geo/entity/" + id + ".geo.json";
            String animationPath = "animations/entity/" + id + ".animation.json";
            String texturePath = "textures/entity/" + id + ".png";

            JsonObject geometry = readJson(helper, geoPath);
            JsonElement identifier = geometry.getAsJsonArray("minecraft:geometry")
                    .get(0).getAsJsonObject()
                    .getAsJsonObject("description").get("identifier");
            helper.assertTrue(identifier != null && identifier.getAsString().equals("geometry." + id),
                    geoPath + " does not describe geometry." + id);

            JsonObject animations = readJson(helper, animationPath).getAsJsonObject("animations");
            for (String clip : new String[]{"idle", "walk", "attack"}) {
                String key = "animation." + SighmonkBosses.MOD_ID + "." + id + "." + clip;
                helper.assertTrue(animations.has(key), animationPath + " is missing " + key);
            }

            helper.assertTrue(resource(texturePath) != null, "missing texture " + texturePath);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void spawnEggsHaveItemModels(GameTestHelper helper) {
        List<DeferredItem<DeferredSpawnEggItem>> eggs = List.of(
                ModEntities.GREEN_BOSS_SPAWN_EGG,
                ModEntities.BLUE_BOSS_SPAWN_EGG,
                ModEntities.RED_BOSS_SPAWN_EGG,
                ModEntities.PURPLE_BOSS_SPAWN_EGG);
        for (DeferredItem<DeferredSpawnEggItem> egg : eggs) {
            String id = BuiltInRegistries.ITEM.getKey(egg.get()).getPath();
            String modelPath = "models/item/" + id + ".json";
            JsonObject model = readJson(helper, modelPath);
            JsonElement parent = model.get("parent");
            helper.assertTrue(parent != null
                            && parent.getAsString().equals("minecraft:item/template_spawn_egg"),
                    modelPath + " does not use minecraft:item/template_spawn_egg");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void dragonPhasesDrawFromFourClasses(GameTestHelper helper) {
        DragonPhaseTable table = DragonPhaseTable.get();
        helper.assertTrue(table != null, "the bundled dragon phase table did not load");
        helper.assertTrue(table.phases().size() == 4,
                "expected four phases, found " + table.phases().size());

        double[] expected = {1.0D, 0.75D, 0.5D, 0.25D};
        for (int i = 0; i < expected.length; i++) {
            DragonPhaseSpec phase = table.phases().get(i);
            helper.assertTrue(Math.abs(phase.startsAt() - expected[i]) < 1.0E-4D,
                    "phase " + i + " starts at " + phase.startsAt() + ", expected " + expected[i]);
            for (DragonAttackType.School school : new DragonAttackType.School[]{DragonAttackType.School.MELEE,
                    DragonAttackType.School.RANGER, DragonAttackType.School.MAGE,
                    DragonAttackType.School.SUMMONER}) {
                helper.assertTrue(phase.hasSchool(school),
                        "phase " + phase.id() + " draws nothing from " + school);
            }
            helper.assertTrue(phase.attacks().stream()
                            .filter(attack -> attack.type().school() == phase.lead()).count() >= 2,
                    "phase " + phase.id() + " is not led by its class");
            for (DragonAttackSpec attack : phase.attacks()) {
                if (attack.damage() > 0.0D) {
                    helper.assertTrue(attack.telegraphTicks() >= 5,
                            "attack " + attack.id() + " damages without a telegraph");
                }
            }
        }

        helper.assertTrue(table.phaseFor(1.0D).id().equals("melee"), "full health is not the melee phase");
        helper.assertTrue(table.phaseFor(0.7D).id().equals("ranger"), "70% health is not the ranger phase");
        helper.assertTrue(table.phaseFor(0.4D).id().equals("mage"), "40% health is not the mage phase");
        helper.assertTrue(table.phaseFor(0.1D).id().equals("summoner"), "10% health is not the summoner phase");
        helper.succeed();
    }

    private static <T extends ApocalypseBoss> void assertBoss(GameTestHelper helper, EntityType<T> type,
            int x, int y, int z, double health) {
        T boss = helper.spawn(type, x, y, z);
        helper.assertTrue(boss.getMaxHealth() == health,
                type.toShortString() + " max health is " + boss.getMaxHealth() + ", expected " + health);
        helper.assertTrue(boss.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0D,
                type.toShortString() + " has no movement speed");
        helper.assertTrue(boss.bossId().equals(type.toShortString()),
                type.toShortString() + " resolves its assets from " + boss.bossId());
    }

    private static JsonObject readJson(GameTestHelper helper, String path) {
        helper.assertTrue(resource(path) != null, "missing resource " + path);
        try (InputStream stream = resource(path)) {
            String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            helper.assertTrue(!json.isBlank(), path + " is empty");
            return JsonParser.parseString(json).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }

    private static InputStream resource(String path) {
        return BossGameTests.class.getResourceAsStream("/assets/" + SighmonkBosses.MOD_ID + "/" + path);
    }

    private BossGameTests() {
    }
}
