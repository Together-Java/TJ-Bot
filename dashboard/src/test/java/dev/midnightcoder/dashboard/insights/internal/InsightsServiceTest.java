package dev.midnightcoder.dashboard.insights.internal;


import dev.midnightcoder.dashboard.common.error.services.ResourceNotFoundException;
import dev.midnightcoder.dashboard.insights.dto.TagEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InsightsServiceTest {
    @TempDir
    Path tempDir;

    private InsightsService service;

    @BeforeEach
    void setUp() throws Exception {
        var databasePath = tempDir.resolve("tags.db");
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
                var statement = connection.createStatement()) {
            statement
                .execute("CREATE TABLE tags (id TEXT NOT NULL PRIMARY KEY, content TEXT NOT NULL)");
        }
        service = new InsightsService(databasePath.toString());
    }

    @Test
    void createsAndUpdatesTagsWithoutReplacingExistingIdentifiers() {
        assertTrue(service.createTag("welcome", "Hello"));
        assertFalse(service.createTag("welcome", "Replacement"));
        assertTrue(service.createTag("existing", "Existing tag"));
        assertEquals(new TagEntry("welcome", "Hello"), service.getTag("welcome"));

        assertFalse(service.updateTag("welcome", "existing", "Replacement"));
        assertEquals(new TagEntry("welcome", "Hello"), service.getTag("welcome"));
        assertTrue(service.updateTag("welcome", "renamed", "Updated content"));
        assertEquals(new TagEntry("renamed", "Updated content"), service.getTag("renamed"));
        assertThrows(ResourceNotFoundException.class, () -> service.getTag("welcome"));
    }

    @Test
    void rejectsUpdatesForUnknownTags() {
        assertThrows(ResourceNotFoundException.class,
                () -> service.updateTag("missing", "missing", "Content"));
    }

    @Test
    void reportsUnknownTagsWhenLoadingForEdit() {
        assertThrows(ResourceNotFoundException.class, () -> service.getTag("missing"));
    }

    @Test
    void reportsTableColumnsRowsAndPageSizeInDatabaseOverview() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + tempDir.resolve("tags.db"));
                var statement = connection.createStatement()) {
            statement.execute("INSERT INTO tags (id, content) VALUES ('welcome', 'Hello')");
        }

        var overview = service.getDatabaseOverview();
        var table = overview.tables().getFirst();

        assertEquals("tags", table.name());
        assertEquals(2, table.columnCount());
        assertEquals(1, table.rowCount());
        assertTrue(table.sizeBytes() > 0);
    }

    @Test
    void persistsTagsToDatabaseConfiguredByBot() throws Exception {
        var databasePath = tempDir.resolve("bot-database.db");
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
                var statement = connection.createStatement()) {
            statement
                .execute("CREATE TABLE tags (id TEXT NOT NULL PRIMARY KEY, content TEXT NOT NULL)");
        }

        var configPath = tempDir.resolve("config.json");
        var objectMapper = new ObjectMapper();
        objectMapper.writeValue(configPath.toFile(),
                Map.of("databasePath", databasePath.toString()));
        var configuredService = new InsightsService("", configPath.toString(), objectMapper);

        assertTrue(configuredService.createTag("configured", "Saved to bot database"));
        assertEquals(new TagEntry("configured", "Saved to bot database"),
                configuredService.getTag("configured"));
    }
}
