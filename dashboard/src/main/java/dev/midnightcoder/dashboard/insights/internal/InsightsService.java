package dev.midnightcoder.dashboard.insights.internal;

import dev.midnightcoder.dashboard.insights.IInsightsService;
import dev.midnightcoder.dashboard.insights.dto.DashboardOverview;
import dev.midnightcoder.dashboard.insights.dto.DatabaseOverview;
import dev.midnightcoder.dashboard.insights.dto.TableOverview;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
@Service
class InsightsService implements IInsightsService {
    private static final Logger logger = LoggerFactory.getLogger(InsightsService.class);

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
        List<TableOverview> tables = new ArrayList<>();

        try (Connection connection = openConnection()) {
            for (String tableName : getTableNames(connection)) {
                int columnCount = getColumnCount(connection, tableName);
                long rowCount = countRows(connection, tableName);
                tables.add(new TableOverview(tableName, columnCount, rowCount));
            }
        } catch (SQLException e) {
            logger.warn("Unable to read insights from the bot's database", e);
        }

        long totalRowCount = tables.stream().mapToLong(TableOverview::rowCount).sum();
        return new DatabaseOverview(tables.size(), totalRowCount, getDatabaseFileSizeBytes(),
                databasePath, tables);
    }

    private long countRows(String tableName) {
        try (Connection connection = openConnection()) {
            return countRows(connection, tableName);
        } catch (SQLException e) {
            logger.warn("Unable to count rows of table '{}'", tableName, e);
            return 0L;
        }
    }

    private long countRows(Connection connection, String tableName) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        }
    }

    private List<String> getTableNames(Connection connection) throws SQLException {
        List<String> tableNames = new ArrayList<>();
        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement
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
        try (Statement statement = connection.createStatement();
                ResultSet resultSet =
                        statement.executeQuery("PRAGMA table_info(" + tableName + ")")) {
            while (resultSet.next()) {
                columnCount++;
            }
        }
        return columnCount;
    }

    private long getDatabaseFileSizeBytes() {
        File file = new File(databasePath);
        return file.isFile() ? file.length() : -1L;
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + databasePath + "?open_mode=1");
    }
}
