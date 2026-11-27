package cn.hbwms.web.access;

import cn.hbwms.core.access.AccessStore;
import cn.hbwms.core.access.AccessStore.Entry;
import cn.hbwms.core.account.SystemMapper;
import cn.hbwms.core.account.UserAccount;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AccessPolicy {
    private static final Set<Features> ADMINISTRATION = EnumSet.of(Features.USERS, Features.ROLES, Features.MENUS, Features.THEMES);
    private final AccessStore store;
    private final SystemMapper users;

    public AccessPolicy(AccessStore store, SystemMapper users) {
        this.store = store;
        this.users = users;
    }

    public boolean admin(String username) {
        UserAccount user = users.user(username);
        return user != null && user.getEnabled() == 1 && store.userRoles(username).contains("ADMIN");
    }

    public Set<Features> permissions(String username, List<Entry> entries) {
        UserAccount user = users.user(username);
        if (user == null || user.getEnabled() != 1) return EnumSet.noneOf(Features.class);
        Set<String> roles = store.userRoles(username);
        Set<String> grants = store.features(roles, entries);
        Set<Features> result = Arrays.stream(Features.values()).filter(feature -> grants.contains(feature.name()))
            .collect(Collectors.toCollection(() -> EnumSet.noneOf(Features.class)));
        result.removeAll(ADMINISTRATION);
        if (roles.contains("ADMIN")) result.addAll(ADMINISTRATION);
        return result;
    }

    public static final class Node {
        public final Entry entry;
        public final String path;
        public final List<Node> children;
        Node(Entry entry, String path, List<Node> children) {
            this.entry = entry;
            this.path = path;
            this.children = children;
        }
        public Entry getEntry() { return entry; }
        public String getPath() { return path; }
        public List<Node> getChildren() { return children; }

        public boolean containsId(String id) {
            return entry.id.equals(id) || children.stream().anyMatch(child -> child.containsId(id));
        }

        public boolean matches(String active) {
            return (active != null && active.equalsIgnoreCase(entry.feature))
                || children.stream().anyMatch(child -> child.matches(active));
        }
    }

    public List<Node> tree(List<Entry> entries, Set<Features> allowed) {
        List<Node> tree = children(entries, null, allowed);
        if (allowed != null) {
            for (Features feature : ADMINISTRATION) {
                if (allowed.contains(feature) && entries.stream().noneMatch(e -> feature.name().equals(e.feature)))
                    tree.add(new Node(new Entry(feature.name(), feature.getTitle(), null, feature.name(), 0),
                        feature.getPath(), Collections.emptyList()));
            }
        }
        return tree;
    }

    private List<Node> children(List<Entry> entries, String parent, Set<Features> allowed) {
        List<Node> nodes = new ArrayList<>();
        for (Entry entry : entries) {
            if (!Objects.equals(parent, entry.parent)) continue;
            List<Node> children = children(entries, entry.id, allowed);
            Features feature = entry.feature == null ? null : Features.valueOf(entry.feature);
            String path = feature == null ? null : feature.getPath();
            if (allowed == null || (feature == null && !children.isEmpty())
                    || (path != null && allowed.contains(feature)))
                nodes.add(new Node(entry, path, children));
        }
        return nodes;
    }
}