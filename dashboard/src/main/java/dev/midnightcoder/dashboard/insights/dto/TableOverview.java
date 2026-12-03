package dev.midnightcoder.dashboard.insights.dto;

/**
 * Overview of a single table inside the bot's database.
 *
 * @param name the name of the table
 * @param columnCount the amount of columns the table has
 * @param rowCount the amount of rows currently stored in the table
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
public record TableOverview(String name, int columnCount, long rowCount) {
}
