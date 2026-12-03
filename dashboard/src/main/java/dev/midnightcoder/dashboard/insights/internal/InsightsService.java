package dev.midnightcoder.dashboard.insights.internal;

import dev.midnightcoder.dashboard.common.error.services.ResourceNotFoundException;
import dev.midnightcoder.dashboard.insights.IInsightsService;
import dev.midnightcoder.dashboard.insights.dto.DashboardOverview;
import dev.midnightcoder.dashboard.insights.dto.DatabaseOverview;
import dev.midnightcoder.dashboard.insights.dto.TableDetail;
import dev.midnightcoder.dashboard.insights.dto.TableOverview;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads read-only insights directly out of the bot's own SQLite database file, defined by
 * {@code tjbot.database.path}. Connections are opened on demand and closed right away, this is not
 * meant to be used for anything performance critical.
 *
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
@Slf4j
@Service
class InsightsService implements IInsightsService {

    private final String databasePath;

    InsightsService(@Value("${tjbot.database.path}") String databasePath) {
        this.databasePath = databasePath;
    }

    @Override
    public DashboardOverview getDashboardOverview() {
        long totalTags = countRows("tags");
        long questionsAsked = countRows("help_threads");
        return new DashboardOverview(totalTags, questionsAsked);
    }

    @Override
    public DatabaseOverview getDatabaseOverview() {
        var tables = new ArrayList<TableOverview>();

        try (var connection = openConnection()) {
            for (var tableName : getTableNames(connection)) {
                int columnCount = getColumnCount(connection, tableName);
                long rowCount = countRows(connection, tableName);
                tables.add(new TableOverview(tableName, columnCount, rowCount));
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

    private long getDatabaseFileSizeBytes() {
        File file = new File(databasePath);
        return file.isFile() ? file.length() : -1L;
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + databasePath + "?open_mode=1");
    }
}
