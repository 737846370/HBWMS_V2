package cn.hbwms.web.account;



import cn.hbwms.core.account.UserService;
import cn.hbwms.core.support.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.*;
import javax.servlet.http.HttpServletRequest;
import cn.hbwms.web.controller.PageSupport;

@Controller
public class AccountController extends PageSupport {
    private final UserService userService;

    public AccountController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login") public String login(Authentication auth){return auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName()) ? "redirect:/" : "login";}
    @GetMapping("/password") public String password(Model m){nav(m,"password","修改密码");return "account/password";}
    @PostMapping("/password") public String password(@RequestParam String oldPassword,@RequestParam String newPassword,@RequestParam String confirmPassword,Authentication a,HttpServletRequest req){if(!newPassword.equals(confirmPassword))throw new BusinessException("两次新密码不一致");userService.changePassword(a.getName(),oldPassword,newPassword);req.getSession().invalidate();SecurityContextHolder.clearContext();return "redirect:/login?changed";}
    @GetMapping("/settings") public String settings(Model m){nav(m,"settings","系统信息");return "account/settings";}
}