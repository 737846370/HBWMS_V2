package cn.hbwms.web.access;

import cn.hbwms.core.access.AccessStore;
import cn.hbwms.core.account.SystemMapper;
import cn.hbwms.core.account.AuditService;
import cn.hbwms.core.account.UserService;
import cn.hbwms.core.support.BusinessException;
import cn.hbwms.web.controller.PageSupport;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;
import java.util.stream.Collectors;

@Controller
public class AccessController extends PageSupport {
    private final AccessStore store;
    private final AccessPolicy policy;
    private final SystemMapper users;
    private final UserService userService;
    private final AuditService audit;

    public AccessController(AccessStore store, AccessPolicy policy, SystemMapper users,
                            UserService userService, AuditService audit) {
        this.store = store;
        this.policy = policy;
        this.users = users;
        this.userService = userService;
        this.audit = audit;
    }

    @GetMapping("/users")
    public String users(@RequestParam(defaultValue="") String q,
                        @RequestParam(defaultValue="") String username,
                        @RequestParam(defaultValue="") String mode, Model model) {
        nav(model, "users", "用户管理");
        Map<String, Set<String>> assignments = new LinkedHashMap<>();
        List<cn.hbwms.core.account.UserAccount> accounts = users.users().stream()
            .filter(user -> matches(q, user.getUsername(), user.getDisplayName())).collect(Collectors.toList());
        model.addAttribute("selectedUser", username.isEmpty() ? null : users.users().stream()
            .filter(user -> username.equals(user.getUsername())).findFirst().orElse(null));
        model.addAttribute("q", q);
        model.addAttribute("mode", mode);
        accounts.forEach(user -> assignments.put(user.getUsername(), store.userRoles(user.getUsername())));
        model.addAttribute("users", accounts);
        model.addAttribute("roles", store.roles());
        model.addAttribute("selectedRoles", username.isEmpty() ? Collections.emptySet() : store.userRoles(username));
        model.addAttribute("assignments", assignments);
        return "access/users";
    }

    @PostMapping("/users/create")
    @org.springframework.transaction.annotation.Transactional
    public String create(@RequestParam String username, @RequestParam String displayName,
                         @RequestParam String password, @RequestParam String role,
                         @RequestParam(required=false) MultipartFile image,
                         Authentication actor, RedirectAttributes redirect) {
        String legacyRole = Arrays.asList("ADMIN", "OPERATOR", "VIEWER").contains(role) ? role : "VIEWER";
        userService.create(username, displayName, password, legacyRole, actor.getName());
        store.assign(username, Collections.singleton(role));
        saveAvatarIfSelected(username, image);
        return done(redirect, "用户已创建", "/users");
    }

    @PostMapping("/users/{username}/roles")
    public String assign(@PathVariable String username, @RequestParam(required=false) List<String> roles,
                         Authentication actor, RedirectAttributes redirect) {
        List<String> codes = values(roles);
        store.assign(username, codes);
        audit.record(actor.getName(), "分配角色", username, String.join(",", codes));
        return done(redirect, "用户角色已更新", "/users");
    }

    @PostMapping("/users/update")
    @org.springframework.transaction.annotation.Transactional
    public String updateUser(@RequestParam String username, @RequestParam String displayName,
                             @RequestParam(required=false) List<String> roles,
                             @RequestParam(required=false) MultipartFile image,
                             Authentication actor, RedirectAttributes redirect) {
        store.updateUser(username, displayName, values(roles));
        saveAvatarIfSelected(username, image);
        audit.record(actor.getName(), "编辑用户", username, displayName);
        return done(redirect, "用户已更新", "/users");
    }

    @PostMapping("/users/delete")
    @org.springframework.transaction.annotation.Transactional
    public String deleteUser(@RequestParam String username, Authentication actor, RedirectAttributes redirect) {
        store.deleteUser(username, actor.getName());
        audit.record(actor.getName(), "删除用户", username, null);
        return done(redirect, "用户已删除", "/users");
    }

    @GetMapping("/roles")
    public String roles(@RequestParam(defaultValue="") String code, @RequestParam(defaultValue="") String q,
                        @RequestParam(defaultValue="") String mode, Model model) {
        nav(model, "roles", "角色管理");
        Map<String,String> roles = store.roles();
        model.addAttribute("roles", roles.entrySet().stream()
            .filter(role -> matches(q, role.getKey(), role.getValue())).collect(Collectors.toList()));
        model.addAttribute("q", q);
        model.addAttribute("mode", mode);
        model.addAttribute("code", code);
        model.addAttribute("roleName", roles.get(code));
        model.addAttribute("grants", store.grants(code));
        model.addAttribute("entries", store.entries().stream().filter(entry -> entry.feature != null)
            .filter(entry -> !EnumSet.of(Features.USERS, Features.ROLES, Features.MENUS, Features.THEMES).contains(Features.valueOf(entry.feature)))
            .collect(Collectors.toList()));
        return "access/roles";
    }

    @PostMapping("/roles/save")
    public String saveRole(@RequestParam String code, @RequestParam String name,
                           @RequestParam(defaultValue="false") boolean newRecord,
                           @RequestParam(required=false) List<String> menus,
                           Authentication actor, RedirectAttributes redirect) {
        store.saveRole(code, name, values(menus), newRecord);
        audit.record(actor.getName(), "保存角色权限", code, name);
        return done(redirect, "角色已保存", "/roles?code=" + code);
    }

    @PostMapping("/roles/delete")
    public String deleteRole(@RequestParam String code, Authentication actor, RedirectAttributes redirect) {
        store.deleteRole(code);
        audit.record(actor.getName(), "删除角色", code, null);
        return done(redirect, "角色已删除", "/roles");
    }

    @GetMapping("/menus")
    public String menus(@RequestParam(defaultValue="") String id, @RequestParam(defaultValue="") String parent,
                        @RequestParam(defaultValue="") String q,
                        @RequestParam(defaultValue="") String mode, Model model) {
        nav(model, "menus", "菜单管理");
        List<AccessStore.Entry> entries = store.entries();
        AccessStore.Entry selected = entries.stream().filter(entry -> entry.id.equals(id)).findFirst()
            .orElse(new AccessStore.Entry("", "", parent, null, 0));
        model.addAttribute("selected", selected);
        List<AccessPolicy.Node> tree = policy.tree(entries, null);
        model.addAttribute("tree", q.trim().isEmpty() ? tree : filterTree(tree, "", q));
        model.addAttribute("q", q);
        model.addAttribute("mode", mode);
        model.addAttribute("directories", entries.stream().filter(e -> e.feature == null && !e.id.equals(selected.id))
            .collect(Collectors.toList()));
        model.addAttribute("features", Features.values());
        return "access/menus";
    }

    @PostMapping("/menus/save")
    public String saveMenu(@RequestParam(defaultValue="") String id, @RequestParam String name,
                           @RequestParam(defaultValue="") String parent,
                           @RequestParam(defaultValue="") String feature, @RequestParam int position,
                           Authentication actor, RedirectAttributes redirect) {
        if (!feature.isEmpty() && Arrays.stream(Features.values()).noneMatch(f -> f.name().equals(feature)))
            throw new BusinessException("功能编码无效");
        String saved = store.saveMenu(id, name, parent.isEmpty() ? null : parent,
            feature.isEmpty() ? null : feature, position);
        audit.record(actor.getName(), "保存菜单", saved, name);
        return done(redirect, "菜单已保存", "/menus?id=" + saved);
    }

    @PostMapping("/menus/delete")
    public String deleteMenu(@RequestParam String id, Authentication actor, RedirectAttributes redirect) {
        store.deleteMenu(id);
        audit.record(actor.getName(), "删除菜单", id, null);
        return done(redirect, "菜单已删除", "/menus");
    }

    private void saveAvatarIfSelected(String username, MultipartFile image) {
        if (image != null && !image.isEmpty())
            store.saveAvatar(username, AvatarImages.normalize(image));
    }

    private List<AccessPolicy.Node> filterTree(List<AccessPolicy.Node> nodes, String prefix, String query) {
        List<AccessPolicy.Node> results = new ArrayList<>();
        for (AccessPolicy.Node node : nodes) {
            String name = prefix.isEmpty() ? node.entry.name : prefix + " › " + node.entry.name;
            List<AccessPolicy.Node> children = filterTree(node.children, name, query);
            if (!children.isEmpty() || matches(query, name, node.entry.feature, node.path))
                results.add(new AccessPolicy.Node(node.entry, node.path, children));
        }
        return results;
    }
    private boolean matches(String query, String... fields) {
        String keyword = clean(query, 80).toLowerCase(Locale.ROOT);
        return Arrays.stream(fields).anyMatch(field -> field != null && field.toLowerCase(Locale.ROOT).contains(keyword));
    }

    private List<String> values(List<String> supplied) {
        return supplied == null ? Collections.emptyList() : supplied;
    }
}