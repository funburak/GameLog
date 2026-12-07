-- SQLite requires explicit unique indexes for ON CONFLICT upserts.
-- Hibernate's DDL update doesn't reliably create them, so we ensure they exist here.
-- IF NOT EXISTS makes this safe to run on every startup.

CREATE UNIQUE INDEX IF NOT EXISTS uk_game_registry_executable
    ON game_registry(executable_name);

CREATE UNIQUE INDEX IF NOT EXISTS uk_gameplay_stat_game_month
    ON gameplay_stat(game_name, year_month);

CREATE UNIQUE INDEX IF NOT EXISTS uk_pending_process_executable
    ON pending_process(executable_name);
