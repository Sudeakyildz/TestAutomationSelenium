package io.gitsec.automation.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class EnvironmentLoader {
    public static final Path DEFAULT_SOURCE_ENV = Path.of(".env.example");

    private final Map<String, String> values;
    private final Optional<Path> source;

    private EnvironmentLoader(Map<String, String> values, Optional<Path> source) {
        this.values = Map.copyOf(values);
        this.source = source;
    }

    public static EnvironmentLoader load() {
        Path configured = configuredPath();
        Map<String, String> values = new LinkedHashMap<>();
        Optional<Path> source = Optional.empty();

        if (configured != null && Files.isRegularFile(configured)) {
            values.putAll(readDotEnv(configured));
            source = Optional.of(configured.toAbsolutePath().normalize());
        }

        System.getenv().forEach((key, value) -> {
            if (value != null && !value.isBlank()) {
                values.put(key, value);
            }
        });
        System.getProperties().forEach((key, value) -> {
            String name = String.valueOf(key);
            if (name.startsWith("env.")) {
                values.put(name.substring(4), String.valueOf(value));
            } else if (value != null && !String.valueOf(value).isBlank()) {
                values.put(name, String.valueOf(value));
            }
        });
        return new EnvironmentLoader(values, source);
    }

    public Optional<String> optional(String key) {
        return Optional.ofNullable(values.get(key)).map(String::trim).filter(value -> !value.isEmpty());
    }

    public String required(String key) {
        return optional(key).orElseThrow(() -> new MissingEnvironmentException(key, source));
    }

    public String valueOrDefault(String key, String defaultValue) {
        return optional(key).orElse(defaultValue);
    }

    public boolean booleanOrDefault(String key, boolean defaultValue) {
        return optional(key).map(Boolean::parseBoolean).orElse(defaultValue);
    }

    public Optional<Path> source() {
        return source;
    }

    private static Path configuredPath() {
        String configured = System.getProperty("env.file");
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured.trim());
        }
        String envPath = System.getenv("GITSEC_ENV_FILE");
        if (envPath != null && !envPath.isBlank()) {
            return Path.of(envPath.trim());
        }
        if (Files.isRegularFile(DEFAULT_SOURCE_ENV)) {
            return DEFAULT_SOURCE_ENV;
        }
        return null;
    }

    private static Map<String, String> readDotEnv(Path path) {
        Map<String, String> result = new LinkedHashMap<>();
        try {
            for (String line : Files.readAllLines(path)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                int idx = trimmed.indexOf('=');
                if (idx > 0) {
                    String key = trimmed.substring(0, idx).trim();
                    String val = trimmed.substring(idx + 1).trim();
                    if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                        val = val.substring(1, val.length() - 1);
                    }
                    result.put(key, val);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read environment file: " + path, exception);
        }
        return result;
    }
}
