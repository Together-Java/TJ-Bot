package dev.midnightcoder.dashboard.insights.dto;

import java.util.List;

/**
 * A read-only overview of the bot's own SQLite database, used to give staff a quick heads up on
 * what is currently living inside of it.
 *
 * @param tableCount the amount of tables the database currently holds
 * @param totalRowCount the sum of rows across all tables
 * @param databaseFileSizeBytes the size of the database file in bytes, or {@code -1} if unknown
 * @param databaseFilePath the path to the database file
 * @param tables the overview of every table in the database
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
public record DatabaseOverview(int tableCount, long totalRowCount, long databaseFileSizeBytes,
        String databaseFilePath, List<TableOverview> tables) {
}
