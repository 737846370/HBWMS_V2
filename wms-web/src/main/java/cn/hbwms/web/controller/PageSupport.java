package cn.hbwms.web.controller;

import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

public abstract class PageSupport {
    protected int page(int value) { return Math.max(1, Math.min(value, 100000)); }

    protected String clean(String value, int limit) {
        if (value == null) return "";
        String text = value.trim();
        return text.length() > limit ? text.substring(0, limit) : text;
    }

    protected void nav(Model model, String key, String title) {
        model.addAttribute("active", key);
        model.addAttribute("title", title);
    }

    protected String done(RedirectAttributes redirect, String message, String path) {
        redirect.addFlashAttribute("success", message);
        return "redirect:" + path;
    }
}