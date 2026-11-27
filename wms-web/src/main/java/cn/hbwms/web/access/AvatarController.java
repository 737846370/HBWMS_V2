package cn.hbwms.web.access;

import cn.hbwms.core.access.AccessStore;
import cn.hbwms.core.account.AuditService;
import cn.hbwms.web.controller.PageSupport;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.*;

@Controller
public class AvatarController extends PageSupport {
    private final AccessStore store;
    private final AuditService audit;

    public AvatarController(AccessStore store, AuditService audit) {
        this.store = store;
        this.audit = audit;
    }

    @GetMapping("/avatars/{username}")
    @ResponseBody
    public ResponseEntity<byte[]> avatar(@PathVariable String username) throws IOException {
        byte[] png = store.avatar(username);
        if (png == null) {
            try (InputStream input = new ClassPathResource("static/assets/access/default-avatar.png").getInputStream()) {
                png = org.springframework.util.StreamUtils.copyToByteArray(input);
            }
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG).body(png);
    }

    @GetMapping("/profile/avatar")
    public String profile(Model model) {
        nav(model, "profile-avatar", "修改头像");
        return "account/avatar";
    }

    @PostMapping("/profile/avatar")
    @Transactional
    public String uploadOwn(@RequestParam MultipartFile image, Authentication actor, RedirectAttributes redirect) {
        String username = actor.getName();
        store.saveAvatar(username, AvatarImages.normalize(image));
        audit.record(username, "上传头像", username, null);
        return done(redirect, "头像已更新", "/profile/avatar");
    }

    @PostMapping("/profile/avatar/reset")
    @Transactional
    public String resetOwn(Authentication actor, RedirectAttributes redirect) {
        String username = actor.getName();
        store.saveAvatar(username, null);
        audit.record(username, "恢复默认头像", username, null);
        return done(redirect, "已恢复默认头像", "/profile/avatar");
    }

    @PostMapping("/users/{username}/avatar")
    public String upload(@PathVariable String username, @RequestParam MultipartFile image,
                         Authentication actor, RedirectAttributes redirect) {
        store.saveAvatar(username, AvatarImages.normalize(image));
        audit.record(actor.getName(), "上传头像", username, null);
        return done(redirect, "头像已更新", "/users");
    }

    @PostMapping("/users/{username}/avatar/reset")
    public String reset(@PathVariable String username, Authentication actor, RedirectAttributes redirect) {
        store.saveAvatar(username, null);
        audit.record(actor.getName(), "恢复默认头像", username, null);
        return done(redirect, "已恢复默认头像", "/users");
    }

}