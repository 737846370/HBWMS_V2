package cn.hbwms.web.config;

import cn.hbwms.core.access.AccessStore;
import cn.hbwms.core.account.SystemMapper;
import cn.hbwms.core.account.UserAccount;
import cn.hbwms.web.access.AccessPolicy;
import cn.hbwms.web.access.Features;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.web.multipart.support.MultipartFilter;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;
import org.springframework.stereotype.Component;

@Configuration
@DependsOn("schemaInitializer")
public class SecurityConfig {
    @Bean public PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }

    @Bean public UserDetailsService userDetailsService(SystemMapper mapper, AccessStore store) {
        return username -> {
            UserAccount user = mapper.user(username);
            if (user == null) throw new UsernameNotFoundException("账号或密码错误");
            return new AccountPrincipal(user, store.userRoles(username));
        };
    }

    static final class AccountPrincipal extends User {
        private final String accountId;

        AccountPrincipal(UserAccount user, java.util.Set<String> roles) {
            super(user.getUsername(), user.getPasswordHash(), user.getEnabled() == 1, true, true, true,
                roles.stream().map(role -> new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + role))
                    .collect(java.util.stream.Collectors.toList()));
            this.accountId = user.getId();
        }
    }

    @Bean
    public FilterRegistrationBean<MultipartFilter> avatarMultipartFilter() {
        MultipartFilter filter = new MultipartFilter() {
            @Override protected org.springframework.web.multipart.MultipartResolver lookupMultipartResolver() {
                return new StandardServletMultipartResolver() {
                    @Override public boolean isMultipart(javax.servlet.http.HttpServletRequest request) {
                        return org.springframework.web.util.WebUtils.getNativeRequest(request,
                            org.springframework.web.multipart.MultipartHttpServletRequest.class) == null
                            && super.isMultipart(request);
                    }
                };
            }
        };
        FilterRegistrationBean<MultipartFilter> registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/users/*", "/profile/avatar");
        registration.setOrder(-101);
        return registration;
    }

    @Bean public SecurityFilterChain securityFilterChain(HttpSecurity http, LoginAuditHandlers handlers) throws Exception {
        http.authorizeRequests()
            .antMatchers("/assets/**", "/login", "/error").permitAll()
            .antMatchers("/logout").authenticated()
            .antMatchers("/", "/password", "/profile/avatar", "/profile/avatar/reset", "/avatars/**").access("isAuthenticated() and @routeAccess.active(authentication)")
            .antMatchers("/actuator/**").access("isAuthenticated() and @routeAccess.active(authentication) and @routeAccess.admin(authentication.name)")
            .anyRequest().access("isAuthenticated() and @routeAccess.active(authentication) and @routeAccess.allowed(authentication.name, request)")
            .and().formLogin().loginPage("/login").successHandler(handlers).failureHandler(handlers)
            .and().logout().logoutSuccessHandler(handlers).invalidateHttpSession(true).deleteCookies("JSESSIONID")
            .and().headers().contentSecurityPolicy("default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; form-action 'self'");
        return http.build();
    }

    @Component("routeAccess")
    public static class RouteAccess {
        private final AccessPolicy policy;
        private final AccessStore store;
        private final SystemMapper users;
        public RouteAccess(AccessPolicy policy, AccessStore store, SystemMapper users) {
            this.policy = policy;
            this.store = store;
            this.users = users;
        }
        public boolean active(org.springframework.security.core.Authentication authentication) {
            UserAccount user = users.user(authentication.getName());
            Object principal = authentication.getPrincipal();
            return user != null && user.getEnabled() == 1
                && (!(principal instanceof AccountPrincipal) || user.getId().equals(((AccountPrincipal) principal).accountId));
        }

        public boolean admin(String username) { return policy.admin(username); }
        public boolean allowed(String username, javax.servlet.http.HttpServletRequest request) {
            String path = request.getServletPath() + (request.getPathInfo() == null ? "" : request.getPathInfo());
            if (path.isEmpty()) path = request.getRequestURI().substring(request.getContextPath().length());
            if (path.length() > 1 && path.endsWith("/")) path = path.substring(0, path.length() - 1);
            Features feature = Features.match(request.getMethod(), path);
            return feature != null && policy.permissions(username, store.entries()).contains(feature);
        }
    }
}