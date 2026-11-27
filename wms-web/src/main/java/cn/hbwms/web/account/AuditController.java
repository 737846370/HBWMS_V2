package cn.hbwms.web.account;

import cn.hbwms.core.account.SystemMapper;
import cn.hbwms.core.support.Page;
import cn.hbwms.web.controller.PageSupport;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuditController extends PageSupport {
    private final SystemMapper system;

    public AuditController(SystemMapper system) { this.system = system; }

    @GetMapping("/audits")
    public String audits(@RequestParam(defaultValue="1") int page, Model model) {
        int number = page(page);
        nav(model, "audits", "操作审计");
        model.addAttribute("page", new Page<>(system.audits((number - 1) * 20, number * 20),
            system.auditCount(), number, 20));
        return "account/audits";
    }
}