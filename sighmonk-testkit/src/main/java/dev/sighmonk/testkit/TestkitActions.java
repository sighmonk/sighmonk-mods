package dev.sighmonk.testkit;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.ModList;

/** Client-thread actions exposed by the testkit; every method runs on the render thread. */
final class TestkitActions {
    private static final String PUFFISH_MOD_ID = "puffish_skills";
    private static final String SKILLS_SCREEN_CLASS = "net.puffish.skillsmod.client.gui.SkillsScreen";
    private static final String RELOADED_SCREEN_CLASS = "codes.atomys.advr.screens.AdvancementReloadedScreen";

    static void sendCommand(String command) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener connection = minecraft.getConnection();
        if (connection == null || minecraft.player == null) {
            throw new TestkitError(409, "no local player");
        }
        connection.sendCommand(command);
    }

    static List<String> availableScreens() {
        List<String> available = new ArrayList<>();
        available.add("advancements");
        if (ModList.get().isLoaded(PUFFISH_MOD_ID)) {
            available.add("skills");
        }
        return available;
    }

    static ScreensResult screens() {
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft.screen;
        String worldName = null;
        if (minecraft.level != null) {
            if (minecraft.getSingleplayerServer() != null) {
                worldName = minecraft.getSingleplayerServer().getWorldData().getLevelName();
            } else if (minecraft.getConnection() != null) {
                var serverData = minecraft.getConnection().getServerData();
                worldName = serverData == null ? null : serverData.name;
            }
        }
        boolean ready = minecraft.getOverlay() == null
                && (screen != null || minecraft.level != null);
        return new ScreensResult(availableScreens(), screenId(screen),
                screen == null ? null : screen.getClass().getName(),
                minecraft.level != null, worldName, ready);
    }

    static ScreenOpenResult openScreen(String id, String category) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null) {
            throw new TestkitError(409, "no local player");
        }
        switch (id) {
            case "advancements" -> minecraft.setScreen(advancementsScreen(minecraft.getConnection()));
            case "skills" -> openSkillsScreen(category);
            default -> throw new TestkitError(404, "unknown screen '" + id + "'; available: "
                    + String.join(", ", availableScreens()));
        }
        Screen screen = minecraft.screen;
        return new ScreenOpenResult(id, screen == null ? null : screen.getClass().getName());
    }

    private static Screen advancementsScreen(ClientPacketListener connection) {
        ClientAdvancements advancements = connection.getAdvancements();
        Screen reloaded = reloadedScreen(advancements);
        return reloaded == null ? new AdvancementsScreen(advancements) : reloaded;
    }

    /**
     * Advancements Reloaded swaps the vanilla screen only at the keybind call site (a redirect of
     * Minecraft#setScreen inside Minecraft#handleKeybinds), so a direct setScreen with the vanilla
     * screen bypasses it. Build its screen the way the mod does, and fall back to vanilla when the
     * class or constructor changed.
     */
    private static Screen reloadedScreen(ClientAdvancements advancements) {
        Class<?> screenClass;
        try {
            screenClass = Class.forName(RELOADED_SCREEN_CLASS);
        } catch (ClassNotFoundException exception) {
            return null;
        }
        try {
            try {
                return (Screen) screenClass.getConstructor(ClientAdvancements.class).newInstance(advancements);
            } catch (NoSuchMethodException ignored) {
                return (Screen) screenClass.getConstructor(ClientAdvancements.class, Screen.class)
                        .newInstance(advancements, null);
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            SighmonkTestkit.LOGGER.warn(
                    "Could not open the Advancements Reloaded screen, using the vanilla screen", exception);
            return null;
        }
    }

    private static void openSkillsScreen(String category) {
        if (!ModList.get().isLoaded(PUFFISH_MOD_ID)) {
            throw new TestkitError(409, "Pufferfish Skills is not installed");
        }
        try {
            Class<?> clientMod = Class.forName("net.puffish.skillsmod.client.SkillsClientMod");
            Object instance = clientMod.getMethod("getInstance").invoke(null);
            if (instance == null) {
                throw new TestkitError(503, "Pufferfish Skills client is not initialized yet");
            }
            Optional<ResourceLocation> target = Optional.empty();
            if (category != null && !category.isBlank()) {
                String normalized = category.indexOf(':') >= 0 ? category : PUFFISH_MOD_ID + ":" + category;
                ResourceLocation location = ResourceLocation.tryParse(normalized);
                if (location == null) {
                    throw new TestkitError(400, "invalid category id: " + category);
                }
                target = Optional.of(location);
            }
            clientMod.getMethod("openScreen", Optional.class).invoke(instance, target);
        } catch (TestkitError error) {
            throw error;
        } catch (ReflectiveOperationException exception) {
            throw new TestkitError(500, "could not open the skills screen: " + exception);
        }
    }

    static byte[] screenshot() {
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget target = minecraft.getMainRenderTarget();
        if (target == null || target.width <= 0 || target.height <= 0) {
            throw new TestkitError(503, "no framebuffer yet");
        }
        NativeImage image = Screenshot.takeScreenshot(target);
        try {
            return image.asByteArray();
        } catch (IOException exception) {
            throw new TestkitError(500, "could not encode the screenshot: " + exception.getMessage());
        } finally {
            image.close();
        }
    }

    static void world(String action, String name) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getOverlay() != null || (minecraft.screen == null && minecraft.level == null)) {
            throw new TestkitError(409, "client is not ready yet");
        }
        if (minecraft.level != null) {
            haltIntegratedServer(minecraft);
            minecraft.level.disconnect();
            minecraft.disconnect(new TitleScreen());
        }
        Path save = minecraft.gameDirectory.toPath().resolve("saves").resolve(name);
        WorldOpenFlows flows = minecraft.createWorldOpenFlows();
        switch (action) {
            case "new" -> {
                if (Files.exists(save)) {
                    throw new TestkitError(409, "world already exists: " + name);
                }
                LevelSettings settings = new LevelSettings(name, GameType.SURVIVAL, false,
                        Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                flows.createFreshLevel(name, settings, WorldOptions.defaultWithRandomSeed(),
                        WorldPresets::createNormalWorldDimensions, new TitleScreen());
            }
            case "load" -> {
                if (!Files.isDirectory(save)) {
                    throw new TestkitError(404, "world not found: " + name);
                }
                flows.openWorld(name, () -> SighmonkTestkit.LOGGER.warn(
                        "Sighmonk Testkit could not open world '{}'", name));
            }
            default -> throw new TestkitError(400, "unknown world action: " + action);
        }
    }

    static void quit() {
        Minecraft minecraft = Minecraft.getInstance();
        haltIntegratedServer(minecraft);
        minecraft.stop();
    }

    /**
     * The integrated server only halts on logout when the leaving player is the singleplayer
     * owner by name. An offline Prism launch (-o name) passes the account's real UUID with that
     * name, so the server recognises the account profile instead and stays up; without this halt
     * the disconnect in {@link #world} loops until the client is killed.
     */
    private static void haltIntegratedServer(Minecraft minecraft) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server != null) {
            server.halt(false);
        }
    }

    static String screenId(Screen screen) {
        if (screen == null) {
            return null;
        }
        if (SKILLS_SCREEN_CLASS.equals(screen.getClass().getName())) {
            return "skills";
        }
        if (screen instanceof AdvancementsScreen || RELOADED_SCREEN_CLASS.equals(screen.getClass().getName())) {
            return "advancements";
        }
        return null;
    }

    record ScreensResult(List<String> available, String current, String currentClass,
                         boolean inWorld, String worldName, boolean ready) {
    }

    record ScreenOpenResult(String id, String screenClass) {
    }

    private TestkitActions() {
    }
}
