package cn.hbwms.web;

import cn.hbwms.core.account.UserService;
import cn.hbwms.core.support.BusinessException;
import cn.hbwms.core.support.Ids;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="app.logging.directory=target/test-logs")
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class FrameworkIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserService users;

    @Test void authenticationAndCsrf() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(post("/users/create")).andExpect(status().isForbidden());
        mvc.perform(formLogin().user("admin").password("Admin@123456")).andExpect(redirectedUrl("/"));
    }

    @Test @WithMockUser(username="admin", roles="ADMIN")
    void remainingPagesRenderWithoutLargeTitles() throws Exception {
        for (String path : new String[]{"/", "/audits", "/users", "/roles", "/menus", "/settings", "/password"})
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(content().string(not(containsString("<h1"))));
        mvc.perform(get("/audits")).andExpect(content().string(containsString("系统管理")));
        for (String path : new String[]{"/tasks", "/locations", "/inventory", "/movements", "/commands", "/api/summary"})
            mvc.perform(get(path)).andExpect(status().isForbidden());
        assertEquals(Long.valueOf(0), jdbc.queryForObject(
            "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME IN "
                + "('HBW2_TASK','HBW2_LOCATION','HBW2_STOCK','HBW2_MOVEMENT','HBW2_COMMAND')", Long.class));
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void themeChangesApplyToEveryoneWithoutRestartAndRequireAdmin() throws Exception {
        mvc.perform(get("/themes").with(user("admin")))
            .andExpect(status().isOk()).andExpect(content().string(containsString("data-theme=\"grid\"")));
        mvc.perform(post("/themes/save").param("themeKey", "industrial")
            .with(user("viewer"))
            .with(csrf()))
            .andExpect(status().isForbidden());
        for (String theme : new String[]{"industrial", "technology", "grid"}) {
            mvc.perform(post("/themes/save").param("themeKey", theme)
                .with(user("admin"))
                .with(csrf()))
                .andExpect(redirectedUrl("/themes"));
            mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-theme=\"" + theme + "\"")));
            mvc.perform(get("/audits").with(user("viewer")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("data-theme=\"" + theme + "\"")));
        }
    }

    @Test void passwordChangeRequiresCurrentPassword() {
        String name = "test_" + Ids.next().substring(0, 10);
        users.create(name, "测试用户", "Initial@12345", "VIEWER", "admin");
        assertThrows(BusinessException.class, () -> users.changePassword(name, "wrong", "Changed@12345"));
        users.changePassword(name, "Initial@12345", "Changed@12345");
    }
}