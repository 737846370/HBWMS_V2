package cn.hbwms.web.config;

import cn.hbwms.core.account.AuditService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Component;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.ServletException;
import java.io.IOException;

/** 登录事件写入 Log4j2 与业务审计；从不记录密码、Cookie、会话ID或请求体。 */
@Component
public class LoginAuditHandlers implements AuthenticationSuccessHandler,AuthenticationFailureHandler,LogoutSuccessHandler {
    private static final Logger log=LogManager.getLogger("HBWMS_SECURITY");
    private final AuditService audit;
    private final SimpleUrlAuthenticationSuccessHandler success=new SimpleUrlAuthenticationSuccessHandler("/");
    public LoginAuditHandlers(AuditService audit){this.audit=audit;success.setAlwaysUseDefaultTargetUrl(true);}
    private String safe(String value){if(value==null)return "anonymous";String cleaned=value.replaceAll("[^A-Za-z0-9_.:-]","_");return cleaned.substring(0,Math.min(30,cleaned.length()));}
    private void record(HttpServletRequest request,String username,String event,String message){
        String actor=safe(username),address=safe(request.getRemoteAddr());request.setAttribute("hbwms.actor",actor);
        if("登录失败".equals(event))log.warn("event={} user={} remote={} result={}",event,actor,address,message);
        else log.info("event={} user={} remote={} result={}",event,actor,address,message);
        try{audit.record(actor,event,actor,"remote="+address+"; "+message);}
        catch(RuntimeException ex){log.error("Login audit database write failed; event={} user={} exception={}",event,actor,ex.getClass().getSimpleName());}
    }
    @Override public void onAuthenticationSuccess(HttpServletRequest req,HttpServletResponse res,Authentication auth) throws IOException,ServletException {
        record(req,auth.getName(),"登录成功","认证通过");success.onAuthenticationSuccess(req,res,auth);
    }
    @Override public void onAuthenticationFailure(HttpServletRequest req,HttpServletResponse res,AuthenticationException ex) throws IOException {
        record(req,req.getParameter("username"),"登录失败","账号或密码错误");res.sendRedirect(req.getContextPath()+"/login?error");
    }
    @Override public void onLogoutSuccess(HttpServletRequest req,HttpServletResponse res,Authentication auth) throws IOException {
        record(req,auth==null?null:auth.getName(),"退出登录","会话已结束");res.sendRedirect(req.getContextPath()+"/login?logout");
    }
}
