package cn.hbwms.web.config;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.core.context.SecurityContext;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.UUID;

/** 请求日志只含方法、路径、状态、耗时、用户名及关联号。 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE+10)
public class RequestLogFilter extends OncePerRequestFilter {
    private static final Logger log=LogManager.getLogger("HBWMS_REQUEST");
    @Override protected boolean shouldNotFilter(HttpServletRequest request){return request.getRequestURI().startsWith(request.getContextPath()+"/assets/");}
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
        String id=UUID.randomUUID().toString().replace("-","");ThreadContext.put("traceId",id);res.setHeader("X-Request-ID",id);
        long start=System.nanoTime();boolean failed=false;
        try{chain.doFilter(req,res);}
        catch(IOException|ServletException|RuntimeException ex){failed=true;log.error("request_processing_failed method={} path={}",req.getMethod(),req.getRequestURI(),ex);throw ex;}
        finally{
            String actor=String.valueOf(req.getAttribute("hbwms.actor"));
            if("null".equals(actor)){
                HttpSession session=req.getSession(false);Object context=session==null?null:session.getAttribute("SPRING_SECURITY_CONTEXT");
                actor=context instanceof SecurityContext && ((SecurityContext)context).getAuthentication()!=null ? ((SecurityContext)context).getAuthentication().getName():"anonymous";
            }
            log.info("method={} path={} status={} durationMs={} user={}",req.getMethod(),req.getRequestURI(),failed?500:res.getStatus(),(System.nanoTime()-start)/1000000,actor);
            ThreadContext.remove("traceId");
        }
    }
}
