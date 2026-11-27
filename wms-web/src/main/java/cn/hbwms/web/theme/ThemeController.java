package cn.hbwms.web.theme;

import cn.hbwms.core.account.AuditService;
import cn.hbwms.core.theme.Theme;
import cn.hbwms.core.theme.ThemeStore;
import cn.hbwms.web.controller.PageSupport;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/themes")
public class ThemeController extends PageSupport {
    private final ThemeStore store;
    private final AuditService audit;

    public ThemeController(ThemeStore store, AuditService audit) {
        this.store = store;
        this.audit = audit;
    }

    @GetMapping
    public String themes(Model model) {
        nav(model, "themes", "主题管理");
        model.addAttribute("themeOptions", Theme.values());
        return "theme/themes";
    }

    @PostMapping("/save")
    @Transactional
    public String save(@RequestParam String themeKey, Authentication actor, RedirectAttributes redirect) {
        Theme theme = Theme.fromKey(themeKey);
        store.save(theme);
        audit.record(actor.getName(), "切换主题", theme.getKey(), theme.getLabel());
        return done(redirect, "已应用「" + theme.getLabel() + "」", "/themes");
    }
}