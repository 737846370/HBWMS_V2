package cn.hbwms.web.controller;

import cn.hbwms.core.access.AccessStore;
import cn.hbwms.core.access.AccessStore.Entry;
import cn.hbwms.core.account.SystemMapper;
import cn.hbwms.core.theme.ThemeStore;
import cn.hbwms.web.access.AccessPolicy;
import cn.hbwms.web.access.Features;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.beans.factory.annotation.Value;
import java.util.*;

@ControllerAdvice
public class PageAdvice {
    private final SystemMapper mapper;
    private final AccessStore store;
    private final AccessPolicy policy;
    private final ThemeStore themes;
    @Value("${app.environment-label:Oracle}") private String environment;
    @Value("${app.demo-login.enabled:false}") private boolean demoLogin;

    public PageAdvice(SystemMapper mapper, AccessStore store, AccessPolicy policy, ThemeStore themes) {
        this.mapper = mapper;
        this.store = store;
        this.policy = policy;
        this.themes = themes;
    }

    @ModelAttribute public void common(Model model, Authentication auth) {
        model.addAttribute("theme", themes.current());
        model.addAttribute("demoLogin", demoLogin);
        model.addAttribute("environment", environment);
        Set<Features> permissions = EnumSet.noneOf(Features.class);
        if (auth != null && !"anonymousUser".equals(auth.getName())) {
            List<Entry> entries = store.entries();
            permissions = policy.permissions(auth.getName(), entries);
            model.addAttribute("navigation", policy.tree(entries, permissions));
            model.addAttribute("currentUser", mapper.user(auth.getName()));
        }
        model.addAttribute("permissions", permissions);
    }
}