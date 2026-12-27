package dev.sighmonk.testkit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLPaths;

/** Loopback HTTP control surface; only started with {@code -Dsighmonk.testkit=true}. */
final class TestkitHttpServer {
    private static final int DEFAULT_PORT = 25560;
    private static final int MAX_BODY_BYTES = 64 * 1024;
    private static final Pattern WORLD_NAME = Pattern.compile("[A-Za-z0-9 _.-]{1,64}");
    private static final Gson GSON = new GsonBuilder().serializeNulls().setPrettyPrinting().create();

    private final String token;
    private final HttpServer server;

    private TestkitHttpServer(int port, String token) throws IOException {
        this.token = token;
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        this.server.createContext("/", this::handle);
        ExecutorService executor = Executors.newFixedThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable, "sighmonk-testkit-http");
            thread.setDaemon(true);
            return thread;
        });
        this.server.setExecutor(executor);
    }

    static void start() {
        int port = resolvePort();
        String token = resolveToken();
        Path tokenFile = FMLPaths.GAMEDIR.get().resolve("testkit.token");
        try {
            Files.writeString(tokenFile, token + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            SighmonkTestkit.LOGGER.warn("Could not write testkit token file {}", tokenFile, exception);
        }
        try {
            TestkitHttpServer handler = new TestkitHttpServer(port, token);
            handler.server.start();
            SighmonkTestkit.LOGGER.info("Sighmonk Testkit listening on http://127.0.0.1:{} (token file {})",
                    port, tokenFile);
        } catch (IOException exception) {
            SighmonkTestkit.LOGGER.error("Sighmonk Testkit could not bind 127.0.0.1:{}", port, exception);
        }
    }

    private static int resolvePort() {
        int port;
        try {
            port = Integer.parseInt(System.getProperty("sighmonk.testkit.port", Integer.toString(DEFAULT_PORT)));
        } catch (NumberFormatException exception) {
            port = DEFAULT_PORT;
        }
        if (port < 1 || port > 65535) {
            SighmonkTestkit.LOGGER.warn("Ignoring invalid sighmonk.testkit.port; using {}", DEFAULT_PORT);
            port = DEFAULT_PORT;
        }
        return port;
    }

    private static String resolveToken() {
        String property = System.getProperty("sighmonk.testkit.token", "").trim();
        if (!property.isEmpty()) {
            return property;
        }
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            if (!authorized(exchange)) {
                exchange.getResponseHeaders().set("WWW-Authenticate", "Bearer");
                sendJson(exchange, 401, error("unauthorized"));
                return;
            }
            String path = normalize(exchange.getRequestURI().getPath());
            String method = exchange.getRequestMethod();
            if (path.equals("/health")) {
                if (!method.equals("GET")) {
                    methodNotAllowed(exchange, "GET");
                    return;
                }
                health(exchange);
            } else if (path.equals("/command")) {
                if (!method.equals("POST")) {
                    methodNotAllowed(exchange, "POST");
                    return;
                }
                command(exchange);
            } else if (path.equals("/chat")) {
                if (!method.equals("GET")) {
                    methodNotAllowed(exchange, "GET");
                    return;
                }
                chat(exchange);
            } else if (path.equals("/screens")) {
                if (!method.equals("GET")) {
                    methodNotAllowed(exchange, "GET");
                    return;
                }
                screens(exchange);
            } else if (path.equals("/screen") || path.startsWith("/screen/")) {
                if (!method.equals("POST")) {
                    methodNotAllowed(exchange, "POST");
                    return;
                }
                screen(exchange, path);
            } else if (path.equals("/screenshot")) {
                if (!method.equals("GET")) {
                    methodNotAllowed(exchange, "GET");
                    return;
                }
                screenshot(exchange);
            } else if (path.equals("/world") || path.startsWith("/world/")) {
                if (!method.equals("POST")) {
                    methodNotAllowed(exchange, "POST");
                    return;
                }
                world(exchange, path);
            } else if (path.equals("/quit")) {
                if (!method.equals("POST")) {
                    methodNotAllowed(exchange, "POST");
                    return;
                }
                quit(exchange);
            } else {
                sendJson(exchange, 404, error("not found"));
            }
        } catch (TestkitError exception) {
            sendJson(exchange, exception.status, error(exception.getMessage()));
        } catch (RuntimeException exception) {
            SighmonkTestkit.LOGGER.warn("Sighmonk Testkit request {} {} failed",
                    exchange.getRequestMethod(), exchange.getRequestURI(), exception);
            sendJson(exchange, 500, error(exception.getClass().getSimpleName() + ": " + exception.getMessage()));
        } finally {
            exchange.close();
        }
    }

    private void health(HttpExchange exchange) throws IOException {
        JsonObject response = ok();
        response.addProperty("mod", SighmonkTestkit.MOD_ID);
        response.addProperty("thread", Thread.currentThread().getName());
        sendJson(exchange, 200, response);
    }

    private void command(HttpExchange exchange) throws IOException {
        String raw = readBody(exchange).trim();
        if (raw.isEmpty()) {
            throw new TestkitError(400, "missing command");
        }
        String command = raw;
        if (raw.startsWith("{")) {
            command = stringValue(parseObject(raw), "command");
        }
        if (command == null) {
            throw new TestkitError(400, "missing command");
        }
        command = command.trim();
        if (command.startsWith("/")) {
            command = command.substring(1).trim();
        }
        if (command.isEmpty()) {
            throw new TestkitError(400, "missing command");
        }
        String executed = command;
        onClient(() -> {
            TestkitActions.sendCommand(executed);
            return Boolean.TRUE;
        }, 15);
        JsonObject response = ok();
        response.addProperty("command", executed);
        sendJson(exchange, 200, response);
    }

    private void chat(HttpExchange exchange) throws IOException {
        String sinceValue = queryParam(exchange.getRequestURI(), "since");
        long since = 0;
        if (sinceValue != null && !sinceValue.isBlank()) {
            try {
                since = Long.parseLong(sinceValue);
            } catch (NumberFormatException exception) {
                throw new TestkitError(400, "invalid since value: " + sinceValue);
            }
            if (since < 0) {
                throw new TestkitError(400, "since must not be negative");
            }
        }
        sendJson(exchange, 200, TestkitChatLog.snapshot(since));
    }

    private void screens(HttpExchange exchange) throws IOException {
        TestkitActions.ScreensResult result = onClient(TestkitActions::screens, 15);
        JsonObject response = ok();
        JsonArray available = new JsonArray();
        result.available().forEach(available::add);
        response.add("available", available);
        response.add("current", nullable(result.current()));
        response.add("currentClass", nullable(result.currentClass()));
        response.addProperty("inWorld", result.inWorld());
        response.addProperty("ready", result.ready());
        response.add("world", nullable(result.worldName()));
        sendJson(exchange, 200, response);
    }

    private void screen(HttpExchange exchange, String path) throws IOException {
        String rest = path.startsWith("/screen/") ? path.substring("/screen/".length()) : "";
        String id;
        String category = null;
        if (!rest.isEmpty()) {
            String[] parts = rest.split("/", 2);
            id = parts[0];
            if (parts.length > 1) {
                category = parts[1];
            }
        } else {
            String raw = readBody(exchange).trim();
            if (raw.startsWith("{")) {
                JsonObject json = parseObject(raw);
                id = stringValue(json, "id");
                category = stringValue(json, "category");
            } else {
                id = raw;
            }
        }
        String queryCategory = queryParam(exchange.getRequestURI(), "category");
        if (queryCategory != null && !queryCategory.isBlank()) {
            category = queryCategory;
        }
        if (id == null || id.isBlank()) {
            throw new TestkitError(400, "missing screen id");
        }
        String screenId = id.trim();
        String targetCategory = category == null || category.isBlank() ? null : category.trim();
        TestkitActions.ScreenOpenResult result = onClient(
                () -> TestkitActions.openScreen(screenId, targetCategory), 30);
        JsonObject response = ok();
        response.addProperty("screen", result.id());
        response.add("class", nullable(result.screenClass()));
        sendJson(exchange, 200, response);
    }

    private void screenshot(HttpExchange exchange) throws IOException {
        byte[] png = onClient(TestkitActions::screenshot, 30);
        sendBytes(exchange, 200, "image/png", png);
    }

    private void world(HttpExchange exchange, String path) throws IOException {
        String rest = path.startsWith("/world/") ? path.substring("/world/".length()) : "";
        String action = null;
        String name = null;
        if (!rest.isEmpty()) {
            String[] parts = rest.split("/", 2);
            action = parts[0];
            if (parts.length > 1) {
                name = parts[1];
            } else {
                String body = readBody(exchange).trim();
                if (body.startsWith("{")) {
                    JsonObject json = parseObject(body);
                    name = stringValue(json, "name");
                } else if (!body.isEmpty()) {
                    name = body;
                }
            }
        } else {
            String body = readBody(exchange).trim();
            if (body.startsWith("{")) {
                JsonObject json = parseObject(body);
                action = stringValue(json, "action");
                name = stringValue(json, "name");
            } else if (!body.isEmpty()) {
                String[] parts = body.split("\\s+", 2);
                action = parts[0];
                if (parts.length > 1) {
                    name = parts[1].trim();
                }
            }
        }
        if (action == null || action.isBlank()) {
            throw new TestkitError(400, "missing world action");
        }
        String worldAction = action.trim();
        if (!worldAction.equals("new") && !worldAction.equals("load")) {
            throw new TestkitError(400, "world action must be 'new' or 'load'");
        }
        if (name == null || name.isBlank()) {
            throw new TestkitError(400, "missing world name");
        }
        String worldName = name.trim();
        if (!WORLD_NAME.matcher(worldName).matches() || worldName.contains("..")) {
            throw new TestkitError(400, "invalid world name: " + worldName);
        }
        String targetAction = worldAction;
        String targetName = worldName;
        onClient(() -> {
            TestkitActions.world(targetAction, targetName);
            return Boolean.TRUE;
        }, 240);
        JsonObject response = ok();
        response.addProperty("action", targetAction);
        response.addProperty("name", targetName);
        sendJson(exchange, 200, response);
    }

    private void quit(HttpExchange exchange) throws IOException {
        sendJson(exchange, 200, ok());
        Thread thread = new Thread(() -> {
            try {
                Thread.sleep(250L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.execute(minecraft::stop);
        }, "sighmonk-testkit-quit");
        thread.setDaemon(true);
        thread.start();
    }

    private boolean authorized(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        String supplied = null;
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            supplied = header.substring(7).trim();
        }
        if (supplied == null || supplied.isEmpty()) {
            supplied = exchange.getRequestHeaders().getFirst("X-Testkit-Token");
        }
        if (supplied == null) {
            return false;
        }
        return MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),
                supplied.trim().getBytes(StandardCharsets.UTF_8));
    }

    private static <T> T onClient(java.util.concurrent.Callable<T> action, long timeoutSeconds) {
        CompletableFuture<T> future = new CompletableFuture<>();
        Minecraft.getInstance().execute(() -> {
            try {
                future.complete(action.call());
            } catch (Throwable throwable) {
                future.completeExceptionally(throwable);
            }
        });
        try {
            return future.get(timeoutSeconds, TimeUnit.SECONDS);
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof TestkitError error) {
                throw error;
            }
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new TestkitError(500, cause == null ? "client task failed" : cause.toString());
        } catch (TimeoutException exception) {
            throw new TestkitError(504, "client did not answer within " + timeoutSeconds + "s");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new TestkitError(500, "interrupted while waiting for the client");
        }
    }

    private static String normalize(String path) {
        if (path == null || path.isEmpty()) {
            return "/";
        }
        String result = path;
        while (result.length() > 1 && result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream input = exchange.getRequestBody()) {
            byte[] bytes = input.readNBytes(MAX_BODY_BYTES + 1);
            if (bytes.length > MAX_BODY_BYTES) {
                throw new TestkitError(413, "request body too large");
            }
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    private static JsonObject parseObject(String raw) {
        try {
            JsonElement element = JsonParser.parseString(raw);
            if (!element.isJsonObject()) {
                throw new TestkitError(400, "expected a JSON object");
            }
            return element.getAsJsonObject();
        } catch (TestkitError error) {
            throw error;
        } catch (RuntimeException exception) {
            throw new TestkitError(400, "invalid JSON body");
        }
    }

    private static String stringValue(JsonObject json, String key) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return null;
        }
        return element.getAsString();
    }

    private static JsonElement nullable(String value) {
        return value == null ? JsonNull.INSTANCE : new com.google.gson.JsonPrimitive(value);
    }

    private static String queryParam(URI uri, String name) {
        String query = uri.getRawQuery();
        if (query == null || query.isEmpty()) {
            return null;
        }
        for (String pair : query.split("&")) {
            int equals = pair.indexOf('=');
            String key = URLDecoder.decode(equals >= 0 ? pair.substring(0, equals) : pair,
                    StandardCharsets.UTF_8);
            if (key.equals(name)) {
                return equals >= 0 ? URLDecoder.decode(pair.substring(equals + 1), StandardCharsets.UTF_8) : "";
            }
        }
        return null;
    }

    private static JsonObject ok() {
        JsonObject json = new JsonObject();
        json.addProperty("ok", true);
        return json;
    }

    private static JsonObject error(String message) {
        JsonObject json = new JsonObject();
        json.addProperty("ok", false);
        json.addProperty("error", message == null ? "unknown error" : message);
        return json;
    }

    private static void methodNotAllowed(HttpExchange exchange, String allowed) throws IOException {
        exchange.getResponseHeaders().set("Allow", allowed);
        sendJson(exchange, 405, error("method not allowed; use " + allowed));
    }

    private static void sendJson(HttpExchange exchange, int status, JsonElement body) throws IOException {
        sendBytes(exchange, status, "application/json; charset=utf-8",
                (GSON.toJson(body) + "\n").getBytes(StandardCharsets.UTF_8));
    }

    private static void sendBytes(HttpExchange exchange, int status, String contentType, byte[] data)
            throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, data.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(data);
        }
    }
}
