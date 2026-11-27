package cn.hbwms.web;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;
@SpringBootTest(properties={"app.logging.directory=target/test-logs","app.demo-login.enabled=false","app.db.seed-demo=false","spring.datasource.url=jdbc:h2:mem:normal_login;MODE=Oracle;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=TRUE"})
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class NormalLoginModeTest {
 @Autowired MockMvc mvc;@Autowired JdbcTemplate jdbc;
 @Test void normalModeDoesNotExposeDemoControlsOrCreateDemoUsers() throws Exception {
  mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(not(containsString("data-demo-password")))).andExpect(content().string(not(containsString("Admin@123456"))));
  assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM HBW2_USER WHERE username IN ('operator','viewer')",Integer.class).intValue());
 }
}
