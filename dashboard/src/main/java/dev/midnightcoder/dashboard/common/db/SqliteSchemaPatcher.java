package dev.midnightcoder.dashboard.common.db;

import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Hibernate's {@code ddl-auto=update} combined with the community SQLite dialect does not reliably
 * detect and add missing columns on an already existing {@code users} table (e.g. a database
 * created before the {@code discord_id} column was introduced). This component patches the live
 * schema on startup so existing databases keep working without requiring a manual migration or a
 * fresh database file.
 *
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-12-03
 */
@Component
@NullMarked
public class SqliteSchemaPatcher {
    private static final Logger log = LoggerFactory.getLogger(SqliteSchemaPatcher.class);

    private final JdbcTemplate jdbcTemplate;

    public SqliteSchemaPatcher(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void patchSchema() {
        addColumnIfMissing("users", "discord_id", "TEXT");
    }

    private void addColumnIfMissing(String table, String column, String columnType) {
        if (!tableExists(table) || columnExists(table, column))
            return;

        log.warn("Column '{}' missing from table '{}', adding it now", column, table);
        jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + columnType);
    }

    private boolean tableExists(String table) {
        var count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM sqlite_master WHERE type='table' AND name=?", Integer.class,
                table);
        return count != null && count > 0;
    }

    private boolean columnExists(String table, String column) {
        List<String> columns = jdbcTemplate.query("PRAGMA table_info(" + table + ")",
                (rs, _) -> rs.getString("name"));
        return columns.stream().anyMatch(column::equalsIgnoreCase);
    }
}
