package cn.hbwms.web.access;

import cn.hbwms.core.access.AccessStore;
import cn.hbwms.core.support.Ids;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.*;

public final class AccessBootstrap {
    private static final String RETIRED_FEATURES =
        "('TASKS','TASK_WRITE','LOCATIONS','LOCATION_WRITE','INVENTORY','INVENTORY_EXPORT','MOVEMENTS','COMMANDS')";

    private AccessBootstrap() {}

    public static void seed(JdbcTemplate jdbc) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM HBW2_ROLE", Long.class) != 0) {
            migrateMenus(jdbc);
            ensureThemeMenu(jdbc);
            return;
        }
        AccessStore store = new AccessStore(jdbc);
        List<String> admin = new ArrayList<>(), basic = new ArrayList<>();
        String operations = add(jdbc, "工作空间", null, null, 10);
        String administration = add(jdbc, "系统管理", null, null, 20);
        int order = 0;
        for (Features feature : Features.values()) {
            String id = add(jdbc, feature.getTitle(), feature == Features.DASHBOARD ? operations : administration,
                feature.name(), ++order);
            admin.add(id);
            if (feature == Features.DASHBOARD || feature == Features.AUDITS) basic.add(id);
        }
        store.saveRole("ADMIN", "管理员", admin);
        store.saveRole("OPERATOR", "操作员", basic);
        store.saveRole("VIEWER", "只读用户", basic);
    }

    private static void migrateMenus(JdbcTemplate jdbc) {
        jdbc.queryForObject("SELECT code FROM HBW2_ROLE WHERE code='ADMIN' FOR UPDATE", String.class);
        String retired = "SELECT id FROM HBW2_MENU WHERE feature IN " + RETIRED_FEATURES;
        if (jdbc.queryForList(retired, String.class).isEmpty()) return;

        List<String> systems = jdbc.queryForList(
            "SELECT id FROM HBW2_MENU WHERE parent_id IS NULL AND feature IS NULL AND name=? ORDER BY sort_order,id",
            String.class, "系统管理");
        String system = systems.isEmpty() ? add(jdbc, "系统管理", null, null, 20) : systems.get(0);
        jdbc.update("UPDATE HBW2_MENU SET parent_id=? WHERE feature='AUDITS'", system);
        jdbc.update("DELETE FROM HBW2_ROLE_MENU WHERE menu_id IN (" + retired + ")");
        jdbc.update("DELETE FROM HBW2_MENU WHERE feature IN " + RETIRED_FEATURES);
    }

    private static void ensureThemeMenu(JdbcTemplate jdbc) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM HBW2_MENU WHERE feature='THEMES'", Long.class) != 0) return;
        List<String> systems = jdbc.queryForList(
            "SELECT id FROM HBW2_MENU WHERE parent_id IS NULL AND feature IS NULL AND name=? ORDER BY sort_order,id",
            String.class, "系统管理");
        String system = systems.isEmpty() ? add(jdbc, "系统管理", null, null, 20) : systems.get(0);
        add(jdbc, Features.THEMES.getTitle(), system, Features.THEMES.name(), 90);
    }

    private static String add(JdbcTemplate jdbc, String name, String parent, String feature, int order) {
        String id = Ids.next();
        jdbc.update("INSERT INTO HBW2_MENU(id,name,parent_id,feature,sort_order) VALUES(?,?,?,?,?)",
            id, name, parent, feature, order);
        return id;
    }
}