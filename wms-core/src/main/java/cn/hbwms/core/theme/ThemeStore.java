package cn.hbwms.core.theme;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ThemeStore {
    private final JdbcTemplate jdbc;

    public ThemeStore(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Theme current() {
        return Theme.fromKey(jdbc.queryForObject(
            "SELECT theme_key FROM HBW2_UI_PREF WHERE id=1", String.class));
    }

    public void save(Theme theme) {
        jdbc.update("UPDATE HBW2_UI_PREF SET theme_key=? WHERE id=1", theme.getKey());
    }

    public static void initialize(JdbcTemplate jdbc) {
        jdbc.queryForObject("SELECT code FROM HBW2_ROLE WHERE code='ADMIN' FOR UPDATE", String.class);
        if (jdbc.queryForObject("SELECT COUNT(*) FROM HBW2_UI_PREF WHERE id=1", Long.class) == 0)
            jdbc.update("INSERT INTO HBW2_UI_PREF(id,theme_key) VALUES(1,?)", Theme.GRID.getKey());
    }
}