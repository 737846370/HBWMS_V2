package cn.hbwms.web.dashboard;

import cn.hbwms.web.controller.PageSupport;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;


@Controller
public class DashboardController extends PageSupport {
    @GetMapping("/")
    public String dashboard(Model model) {
        nav(model, "dashboard", "运行总览");
        return "dashboard/dashboard";
    }
}