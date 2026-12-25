package dev.midnightcoder.dashboard.insights.internal;

import dev.midnightcoder.dashboard.common.error.services.ResourceNotFoundException;
import dev.midnightcoder.dashboard.insights.IInsightsService;
import dev.midnightcoder.dashboard.insights.dto.DashboardOverview;
import dev.midnightcoder.dashboard.insights.dto.DatabaseOverview;
import dev.midnightcoder.dashboard.insights.dto.TableDetail;
import dev.midnightcoder.dashboard.insights.dto.TableOverview;
import dev.midnightcoder.dashboard.insights.dto.TagEntry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.io.File;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
@Slf4j
@Service
class InsightsService implements IInsightsService {

    private final String databasePath;

    @Autowired
    InsightsService(@Value("${tjbot.database.path}") String databasePath,
            @Value("${tjbot.config.path:config.json}") String configPath,
            ObjectMapper objectMapper) {
        this.databasePath = BotDatabasePathResolver.resolve(databasePath, configPath, objectMapper);
    }

    InsightsService(String databasePath) {
        this.databasePath = Path.of(databasePath).toAbsolutePath().normalize().toString();
    }

    @Override
    public DashboardOverview getDashboardOverview() {
        long totalTags = countRows("tags");
        long questionsAsked = countRows("help_threads");
        long bookmarks = countRows("bookmarks");
        long metricEvents = countRows("metric_events");
        long pendingReminders = countRows("pending_reminders");
        return new DashboardOverview(totalTags, bookmarks, questionsAsked, metricEvents, pendingReminders);
    }

    @Override
    public DatabaseOverview getDatabaseOverview() {
        var tables = new ArrayList<TableOverview>();

        try (var connection = openConnection()) {
            for (var tableName : getTableNames(connection)) {
                int columnCount = getColumnCount(connection, tableName);
                long rowCount = countRows(connection, tableName);
                long sizeBytes = getTableSizeBytes(connection, tableName);
                tables.add(new TableOverview(tableName, columnCount, rowCount, sizeBytes));
            }
        } catch (SQLException e) {
            log.warn("Unable to read insights from the bot's database", e);
        }

        var totalRowCount = tables.stream().mapToLong(TableOverview::rowCount).sum();
        return new DatabaseOverview(tables.size(), totalRowCount, getDatabaseFileSizeBytes(),
                databasePath, tables);
    }

    private long countRows(String tableName) {
        try (var connection = openConnection()) {
            return countRows(connection, tableName);
        } catch (SQLException e) {
            log.warn("Unable to count rows of table '{}'", tableName, e);
            return 0L;
        }
    }

    private long countRows(Connection connection, String tableName) throws SQLException {
        try (var statement = connection.createStatement();
                var resultSet = statement.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        }
    }

    private List<String> getTableNames(Connection connection) throws SQLException {
        var tableNames = new ArrayList<String>();
        try (var statement = connection.createStatement();
                var resultSet = statement
                    .executeQuery("SELECT name FROM sqlite_master WHERE type = 'table' "
                            + "AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'flyway_%'")) {
            while (resultSet.next()) {
                tableNames.add(resultSet.getString("name"));
            }
        }
        return tableNames;
    }

    private int getColumnCount(Connection connection, String tableName) throws SQLException {
        int columnCount = 0;
        try (var statement = connection.createStatement();
                var resultSet = statement.executeQuery("PRAGMA table_info(" + tableName + ")")) {
            while (resultSet.next()) {
                columnCount++;
            }
        }
        return columnCount;
    }

    private long getTableSizeBytes(Connection connection, String tableName) {
        try (var statement = connection.prepareStatement(
                "SELECT COALESCE(SUM(pgsize), 0) FROM dbstat WHERE name = ?")) {
            statement.setString(1, tableName);
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            log.warn("Unable to read size of table '{}'", tableName, e);
            return -1L;
        }
    }

    @Override
    public TableDetail getTableDetail(String tableName) {
        var columnNames = new ArrayList<String>();
        var rows = new ArrayList<List<String>>();

        try (var connection = openConnection()) {
            if (!getTableNames(connection).contains(tableName)) {
                throw new ResourceNotFoundException("Table", tableName);
            }

            try (var statement = connection.createStatement();
                    var resultSet = statement.executeQuery("SELECT * FROM " + tableName)) {
                var metaData = resultSet.getMetaData();
                int columnCount = metaData.getColumnCount();
                for (int i = 1; i <= columnCount; i++) {
                    columnNames.add(metaData.getColumnName(i));
                }

                while (resultSet.next()) {
                    var row = new ArrayList<String>(columnCount);
                    for (int i = 1; i <= columnCount; i++) {
                        row.add(resultSet.getString(i));
                    }
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            log.warn("Unable to read details of table '{}'", tableName, e);
        }

        return new TableDetail(tableName, columnNames, rows);
    }

    @Override
    public TagEntry getTag(String id) {
        try (var connection = openConnection();
                var statement =
                        connection.prepareStatement("SELECT id, content FROM tags WHERE id = ?")) {
            statement.setString(1, id);
            try (var resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new ResourceNotFoundException("Tag", id);
                }
                return new TagEntry(resultSet.getString("id"), resultSet.getString("content"));
            }
        } catch (SQLException e) {
            log.warn("Unable to read tag '{}'", id, e);
            throw new IllegalStateException("Unable to read tag", e);
        }
    }

    @Override
    public boolean createTag(String id, String content) {
        try (var connection = openWriteConnection();
                var statement = connection.prepareStatement(
                        "INSERT INTO tags (id, content) VALUES (?, ?) ON CONFLICT(id) DO NOTHING")) {
            statement.setString(1, id);
            statement.setString(2, content);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            log.warn("Unable to create tag '{}'", id, e);
            throw new IllegalStateException("Unable to create tag", e);
        }
    }

    @Override
    public boolean updateTag(String existingId, String id, String content) {
        try (var connection = openWriteConnection();
                var statement = connection.prepareStatement(
                        "UPDATE OR IGNORE tags SET id = ?, content = ? WHERE id = ?")) {
            statement.setString(1, id);
            statement.setString(2, content);
            statement.setString(3, existingId);
            if (statement.executeUpdate() == 0) {
                try (var lookup = connection.prepareStatement("SELECT 1 FROM tags WHERE id = ?")) {
                    lookup.setString(1, existingId);
                    try (var resultSet = lookup.executeQuery()) {
                        if (resultSet.next()) {
                            return false;
                        }
                    }
                }
                throw new ResourceNotFoundException("Tag", existingId);
            }
            return true;
        } catch (SQLException e) {
            log.warn("Unable to update tag '{}'", existingId, e);
            throw new IllegalStateException("Unable to update tag", e);
        }
    }

    private long getDatabaseFileSizeBytes() {
        File file = new File(databasePath);
        return file.isFile() ? file.length() : -1L;
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + databasePath + "?open_mode=1");
    }

    private Connection openWriteConnection() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + databasePath + "?open_mode=2");
    }
}
