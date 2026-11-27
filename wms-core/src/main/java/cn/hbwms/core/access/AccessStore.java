package cn.hbwms.core.access;

import cn.hbwms.core.support.BusinessException;
import cn.hbwms.core.support.Ids;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AccessStore {
    public static final class Entry {
        public final String id, name, parent, feature;
        public final int position;
        public Entry(String id, String name, String parent, String feature, int position) {
            this.id = id;
            this.name = name;
            this.parent = parent;
            this.feature = feature;
            this.position = position;
        }
        public String getId() { return id; }
        public String getName() { return name; }
        public String getParent() { return parent; }
        public String getFeature() { return feature; }
        public int getPosition() { return position; }
    }

    private final JdbcTemplate jdbc;

    public AccessStore(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Map<String,String> roles() {
        Map<String,String> roles = new LinkedHashMap<>();
        jdbc.query("SELECT code, name FROM HBW2_ROLE ORDER BY code", rs -> {
            roles.put(rs.getString(1), rs.getString(2));
        });
        return roles;
    }

    public Set<String> userRoles(String username) {
        return new LinkedHashSet<>(jdbc.queryForList(
            "SELECT role_code FROM HBW2_USER_ROLE WHERE username=? UNION ALL "
            + "SELECT role FROM HBW2_USER WHERE username=? AND NOT EXISTS "
            + "(SELECT 1 FROM HBW2_USER_ROLE WHERE username=?)",
            String.class, username, username, username));
    }

    public Set<String> grants(String code) {
        return new HashSet<>(jdbc.queryForList(
            "SELECT menu_id FROM HBW2_ROLE_MENU WHERE role_code=?", String.class, code));
    }

    public List<Entry> entries() {
        return jdbc.query("SELECT id, name, parent_id, feature, sort_order FROM HBW2_MENU ORDER BY sort_order, id",
            (rs, i) -> new Entry(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5)));
    }

    public Set<String> features(Set<String> roles, List<Entry> entries) {
        Set<String> ids = new HashSet<>();
        roles.forEach(role -> ids.addAll(grants(role)));
        return entries.stream().filter(entry -> entry.feature != null && ids.contains(entry.id))
            .map(entry -> entry.feature).collect(Collectors.toSet());
    }

    @Transactional
    public void assign(String username, Collection<String> codes) {
        if (!exists("SELECT COUNT(*) FROM HBW2_USER WHERE username=?", username))
            throw new BusinessException("用户不存在");
        if (codes.isEmpty() || !roles().keySet().containsAll(codes))
            throw new BusinessException("请至少选择一个有效角色");
        if ("admin".equals(username) && userRoles(username).contains("ADMIN") && !codes.contains("ADMIN"))
            throw new BusinessException("引导管理员须保留管理员角色");
        jdbc.queryForObject("SELECT id FROM HBW2_USER WHERE username=? FOR UPDATE", String.class, username);
        jdbc.update("DELETE FROM HBW2_USER_ROLE WHERE username=?", username);
        for (String code : new LinkedHashSet<>(codes))
            jdbc.update("INSERT INTO HBW2_USER_ROLE(username,role_code) VALUES(?,?)", username, code);
    }

    @Transactional
    public void updateUser(String username, String displayName, Collection<String> roles) {
        if (displayName.trim().isEmpty() || displayName.length() > 40)
            throw new BusinessException("显示名称须为1～40字");
        assign(username, roles);
        jdbc.update("UPDATE HBW2_USER SET display_name=? WHERE username=?", displayName.trim(), username);
    }

    @Transactional
    public void deleteUser(String username, String actor) {
        if ("admin".equals(username) || username.equals(actor))
            throw new BusinessException("不能删除引导管理员或当前登录用户");
        if (!exists("SELECT COUNT(*) FROM HBW2_USER WHERE username=?", username))
            throw new BusinessException("用户不存在");
        jdbc.queryForObject("SELECT id FROM HBW2_USER WHERE username=? FOR UPDATE", String.class, username);
        jdbc.update("DELETE FROM HBW2_AVATAR WHERE username=?", username);
        jdbc.update("DELETE FROM HBW2_USER_ROLE WHERE username=?", username);
        jdbc.update("DELETE FROM HBW2_USER WHERE username=?", username);
    }

    @Transactional
    public void saveRole(String code, String name, Collection<String> ids) {
        saveRole(code, name, ids, false);
    }

    @Transactional
    public void saveRole(String code, String name, Collection<String> ids, boolean newRecord) {
        if (exists("SELECT COUNT(*) FROM HBW2_ROLE WHERE code=?", "ADMIN")) lockMenu();
        if (!code.matches("[A-Z][A-Z0-9_]{0,19}") || name.trim().isEmpty() || name.length() > 40)
            throw new BusinessException("请填写有效的角色编码和名称");
        if (newRecord && exists("SELECT COUNT(*) FROM HBW2_ROLE WHERE code=?", code))
            throw new BusinessException("角色编码已存在");
        Set<String> menuIds = entries().stream().map(entry -> entry.id).collect(Collectors.toSet());
        if (!menuIds.containsAll(ids)) throw new BusinessException("菜单已变更，请重新选择");
        if (jdbc.update("UPDATE HBW2_ROLE SET name=? WHERE code=?", name.trim(), code) == 0)
            jdbc.update("INSERT INTO HBW2_ROLE(code,name) VALUES(?,?)", code, name.trim());
        jdbc.update("DELETE FROM HBW2_ROLE_MENU WHERE role_code=?", code);
        for (String id : new LinkedHashSet<>(ids))
            jdbc.update("INSERT INTO HBW2_ROLE_MENU(role_code,menu_id) VALUES(?,?)", code, id);
    }

    @Transactional
    public void deleteRole(String code) {
        if (Arrays.asList("ADMIN","OPERATOR","VIEWER").contains(code))
            throw new BusinessException("内置角色不可删除");
        if (exists("SELECT COUNT(*) FROM HBW2_USER_ROLE WHERE role_code=?", code))
            throw new BusinessException("该角色已分配给用户");
        jdbc.update("DELETE FROM HBW2_ROLE_MENU WHERE role_code=?", code);
        jdbc.update("DELETE FROM HBW2_ROLE WHERE code=?", code);
    }

    @Transactional
    public String saveMenu(String id, String title, String parent, String feature, int position) {
        lockMenu();
        if (title.trim().isEmpty() || title.length() > 40) throw new BusinessException("菜单名称须为1～40字");
        Map<String,Entry> byId = entries().stream().collect(Collectors.toMap(e -> e.id, e -> e));
        if (parent != null && (!byId.containsKey(parent) || byId.get(parent).feature != null))
            throw new BusinessException("上级节点必须是目录");
        for (String cursor = parent; cursor != null; cursor = byId.get(cursor).parent)
            if (cursor.equals(id)) throw new BusinessException("上级节点不能是自身或下级");
        if (feature != null && byId.values().stream().anyMatch(e -> id.equals(e.parent) || (feature.equals(e.feature) && !id.equals(e.id))))
            throw new BusinessException("该功能已绑定，或当前目录仍有子节点");
        if (id.isEmpty()) {
            String newId = Ids.next();
            jdbc.update("INSERT INTO HBW2_MENU(id,name,parent_id,feature,sort_order) VALUES(?,?,?,?,?)",
                newId, title.trim(), parent, feature, position);
            return newId;
        }
        Entry previous = byId.get(id);
        if (previous == null) throw new BusinessException("菜单不存在");
        if (!Objects.equals(previous.feature, feature))
            jdbc.update("DELETE FROM HBW2_ROLE_MENU WHERE menu_id=?", id);
        jdbc.update("UPDATE HBW2_MENU SET name=?,parent_id=?,feature=?,sort_order=? WHERE id=?",
            title.trim(), parent, feature, position, id);
        return id;
    }

    @Transactional
    public void deleteMenu(String id) {
        lockMenu();
        if (exists("SELECT COUNT(*) FROM HBW2_MENU WHERE parent_id=?", id))
            throw new BusinessException("请先删除或移动子菜单");
        jdbc.update("DELETE FROM HBW2_ROLE_MENU WHERE menu_id=?", id);
        jdbc.update("DELETE FROM HBW2_MENU WHERE id=?", id);
    }

    private void lockMenu() {
        jdbc.queryForObject("SELECT code FROM HBW2_ROLE WHERE code='ADMIN' FOR UPDATE", String.class);
    }

    public byte[] avatar(String username) {
        List<byte[]> rows = jdbc.query("SELECT image_data FROM HBW2_AVATAR WHERE username=?",
            (rs, i) -> rs.getBytes(1), username);
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Transactional
    public void saveAvatar(String username, byte[] png) {
        if (!exists("SELECT COUNT(*) FROM HBW2_USER WHERE username=?", username))
            throw new BusinessException("用户不存在");
        jdbc.queryForObject("SELECT id FROM HBW2_USER WHERE username=? FOR UPDATE", String.class, username);
        jdbc.update("DELETE FROM HBW2_AVATAR WHERE username=?", username);
        if (png != null)
            jdbc.update("INSERT INTO HBW2_AVATAR(username,image_data) VALUES(?,?)",
                ps -> { ps.setString(1, username); ps.setBlob(2, new java.io.ByteArrayInputStream(png)); });
    }

    private boolean exists(String sql, String key) {
        return jdbc.queryForObject(sql, Long.class, key) > 0;
    }
}