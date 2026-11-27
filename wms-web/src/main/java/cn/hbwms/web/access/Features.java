package cn.hbwms.web.access;

import org.springframework.util.AntPathMatcher;
import java.util.Arrays;
import java.util.List;

public enum Features {
    DASHBOARD("运行总览", "/", "GET /"),
    AUDITS("操作审计", "/audits", "GET /audits"),
    USERS("用户管理", "/users", "GET /users", "POST /users/**"),
    ROLES("角色管理", "/roles", "GET /roles", "POST /roles/**"),
    MENUS("菜单管理", "/menus", "GET /menus", "POST /menus/**"),
    THEMES("主题管理", "/themes", "GET /themes", "POST /themes/save"),
    SETTINGS("系统信息", "/settings", "GET /settings");

    private static final AntPathMatcher PATHS = new AntPathMatcher();
    private final String title;
    private final String path;
    private final List<String> routes;

    Features(String title, String path, String... routes) {
        this.title = title;
        this.path = path;
        this.routes = Arrays.asList(routes);
    }

    public String getTitle() { return title; }
    public String getPath() { return path; }

    public static Features match(String method, String path) {
        String verb = "HEAD".equals(method) ? "GET" : method;
        return Arrays.stream(values()).filter(feature -> feature.routes.stream().anyMatch(route -> {
            String[] parts = route.split(" ", 2);
            return parts[0].equals(verb) && PATHS.match(parts[1], path);
        })).findFirst().orElse(null);
    }
}