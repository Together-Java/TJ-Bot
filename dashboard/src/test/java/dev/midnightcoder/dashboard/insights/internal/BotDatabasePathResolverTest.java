package dev.midnightcoder.dashboard.insights.internal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BotDatabasePathResolverTest {
    @TempDir
    Path tempDir;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void resolvesDatabasePathFromBotConfig() throws Exception {
        var configPath = tempDir.resolve("config.json");
        objectMapper.writeValue(configPath.toFile(), Map.of("databasePath", "data/bot.db"));

        assertEquals(Path.of("data/bot.db").toAbsolutePath().normalize().toString(),
                BotDatabasePathResolver.resolve("", configPath.toString(), objectMapper));
    }

    @Test
    void explicitDatabasePathOverridesBotConfig() throws Exception {
        var configPath = tempDir.resolve("config.json");
        objectMapper.writeValue(configPath.toFile(), Map.of("databasePath", "configured.db"));

        assertEquals(Path.of("override.db").toAbsolutePath().normalize().toString(),
                BotDatabasePathResolver.resolve("override.db", configPath.toString(),
                        objectMapper));
    }
}
