package dev.midnightcoder.dashboard.insights.internal;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;

final class BotDatabasePathResolver {
    private BotDatabasePathResolver() {
        throw new UnsupportedOperationException("Utility class, construction not supported");
    }

    static String resolve(String databasePathOverride, String configPath,
            ObjectMapper objectMapper) {
        if (databasePathOverride != null && !databasePathOverride.isBlank()) {
            return toAbsolutePath(databasePathOverride);
        }

        Path configFile = findConfigFile(Path.of(configPath));
        JsonNode config = objectMapper.readTree(configFile.toFile());
        JsonNode databasePath = config.get("databasePath");
        if (databasePath == null || !databasePath.isTextual() || databasePath.asText().isBlank()) {
            throw new IllegalStateException(
                    "The bot config does not contain a valid databasePath: " + configFile);
        }
        return resolveDatabasePath(databasePath.asText());
    }

    private static Path findConfigFile(Path configPath) {
        Path absoluteConfigPath = configPath.toAbsolutePath().normalize();
        if (Files.isRegularFile(absoluteConfigPath)) {
            return absoluteConfigPath;
        }

        if (configPath.getParent() == null) {
            Path parentConfigPath = Path.of("..").resolve(configPath).toAbsolutePath().normalize();
            if (Files.isRegularFile(parentConfigPath)) {
                return parentConfigPath;
            }
        }

        throw new IllegalStateException("Bot config file not found: " + absoluteConfigPath);
    }

    private static String resolveDatabasePath(String databasePath) {
        return Path.of(databasePath).toAbsolutePath().normalize().toString();
    }

    private static String toAbsolutePath(String databasePath) {
        return Path.of(databasePath).toAbsolutePath().normalize().toString();
    }
}
