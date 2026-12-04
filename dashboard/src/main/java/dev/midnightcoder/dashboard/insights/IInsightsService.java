package dev.midnightcoder.dashboard.insights;

import dev.midnightcoder.dashboard.insights.dto.DashboardOverview;
import dev.midnightcoder.dashboard.insights.dto.DatabaseOverview;
import dev.midnightcoder.dashboard.insights.dto.TableDetail;
import dev.midnightcoder.dashboard.insights.dto.TagEntry;

/**
 * Service providing insights into the bot's own SQLite database and managing dashboard tags.
 *
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
public interface IInsightsService {

    /**
     * Provides a lightweight overview meant to be shown to normal users on the home page.
     *
     * @return the overview
     */
    DashboardOverview getDashboardOverview();

    /**
     * Provides a detailed overview of every table currently living inside the bot's database.
     *
     * @return the overview
     */
    DatabaseOverview getDatabaseOverview();

    /**
     * Provides a detailed view of a single table inside the bot's database, including its column
     * names and current rows.
     *
     * @param tableName the name of the table to look up
     * @return the detail of the requested table
     */
    TableDetail getTableDetail(String tableName);

    /**
     * Retrieves a tag by its identifier.
     *
     * @param id the tag identifier
     * @return the tag
     */
    TagEntry getTag(String id);

    /**
     * Creates a tag unless its identifier is already in use.
     *
     * @param id the tag identifier
     * @param content the tag content
     * @return whether the tag was created
     */
    boolean createTag(String id, String content);

    /**
     * Updates an existing tag, unless the new identifier is already in use.
     *
     * @param existingId the current tag identifier
     * @param id the new tag identifier
     * @param content the new tag content
     * @return whether the tag was updated
     */
    boolean updateTag(String existingId, String id, String content);

}
