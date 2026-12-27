package dev.sighmonk.testkit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

/** Resolves the listener switch, port and token: system property over config file over default. */
final class TestkitConfig {
    static final String CONFIG_FILE = "config/sighmonk-testkit.toml";
    static final int DEFAULT_PORT = 25560;
    private static final String ENABLED_PROPERTY = "sighmonk.testkit";
    private static final String PORT_PROPERTY = "sighmonk.testkit.port";
    private static final String TOKEN_PROPERTY = "sighmonk.testkit.token";

    private final boolean enabled;
    private final int port;
    private final String token;

    private TestkitConfig(boolean enabled, int port, String token) {
        this.enabled = enabled;
        this.port = port;
        this.token = token;
    }

    boolean enabled() {
        return enabled;
    }

    int port() {
        return port;
    }

    String token() {
        return token;
    }

    static TestkitConfig resolve(Path gameDir) {
        Path file = gameDir.resolve(CONFIG_FILE);
        Map<String, String> values = read(file);
        return new TestkitConfig(resolveEnabled(values, file), resolvePort(values, file), resolveToken(values));
    }

    private static boolean resolveEnabled(Map<String, String> values, Path file) {
        String property = System.getProperty(ENABLED_PROPERTY);
        if (property != null) {
            return Boolean.parseBoolean(property.trim());
        }
        String value = values.get("enabled");
        if (value == null) {
            return false;
        }
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        SighmonkTestkit.LOGGER.warn("Ignoring invalid enabled value '{}' in {}", value, file);
        return false;
    }

    private static int resolvePort(Map<String, String> values, Path file) {
        String property = System.getProperty(PORT_PROPERTY);
        if (property != null && !property.isBlank()) {
            Integer port = parsePort(property, "-D" + PORT_PROPERTY);
            if (port != null) {
                return port;
            }
        }
        String value = values.get("port");
        if (value != null && !value.isBlank()) {
            Integer port = parsePort(value, file.toString());
            if (port != null) {
                return port;
            }
        }
        return DEFAULT_PORT;
    }

    private static Integer parsePort(String value, String source) {
        try {
            int port = Integer.parseInt(value.trim());
            if (port >= 1 && port <= 65535) {
                return port;
            }
        } catch (NumberFormatException ignored) {
            // Falls through to the warning below.
        }
        SighmonkTestkit.LOGGER.warn("Ignoring invalid port '{}' from {}", value, source);
        return null;
    }

    private static String resolveToken(Map<String, String> values) {
        String property = System.getProperty(TOKEN_PROPERTY);
        if (property != null && !property.isBlank()) {
            return property.trim();
        }
        String value = values.get("token");
        if (value != null && !value.isBlank()) {
            return value.trim();
        }
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static Map<String, String> read(Path file) {
        Map<String, String> values = new HashMap<>();
        if (!Files.isRegularFile(file)) {
            return values;
        }
        try {
            for (String rawLine : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String line = rawLine;
                if (line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                line = stripComment(line).trim();
                if (line.isEmpty() || line.startsWith("[")) {
                    continue;
                }
                int equals = line.indexOf('=');
                if (equals <= 0) {
                    continue;
                }
                String key = unquote(line.substring(0, equals).trim());
                String value = unquote(line.substring(equals + 1).trim());
                values.put(key, value);
            }
        } catch (IOException exception) {
            SighmonkTestkit.LOGGER.warn("Could not read testkit config {}", file, exception);
        }
        return values;
    }

    private static String stripComment(String line) {
        boolean inDouble = false;
        boolean inSingle = false;
        for (int index = 0; index < line.length(); index++) {
            char current = line.charAt(index);
            if (inDouble) {
                if (current == '\\') {
                    index++;
                } else if (current == '"') {
                    inDouble = false;
                }
            } else if (inSingle) {
                if (current == '\'') {
                    inSingle = false;
                }
            } else if (current == '"') {
                inDouble = true;
            } else if (current == '\'') {
                inSingle = true;
            } else if (current == '#') {
                return line.substring(0, index);
            }
        }
        return line;
    }

    private static String unquote(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if (first == '"' && last == '"') {
                return unescapeDoubleQuoted(value.substring(1, value.length() - 1));
            }
            if (first == '\'' && last == '\'') {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }

    private static String unescapeDoubleQuoted(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (current != '\\' || index + 1 >= value.length()) {
                result.append(current);
                continue;
            }
            char escaped = value.charAt(++index);
            switch (escaped) {
                case 'n' -> result.append('\n');
                case 'r' -> result.append('\r');
                case 't' -> result.append('\t');
                case '"' -> result.append('"');
                case '\\' -> result.append('\\');
                default -> result.append(escaped);
            }
        }
        return result.toString();
    }
}
