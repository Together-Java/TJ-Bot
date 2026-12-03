package dev.midnightcoder.dashboard.insights;

import dev.midnightcoder.dashboard.insights.dto.DashboardOverview;
import dev.midnightcoder.dashboard.insights.dto.DatabaseOverview;
import dev.midnightcoder.dashboard.insights.dto.TableDetail;

/**
 * Service providing read-only insights into the bot's own SQLite database, used to give both normal
 * users and staff a quick heads up on what is currently living inside of it.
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
     * Provides a detailed, read-only view of a single table inside the bot's database, including
     * its column names and current rows.
     *
     * @param tableName the name of the table to look up
     * @return the detail of the requested table
     */
    TableDetail getTableDetail(String tableName);

}
