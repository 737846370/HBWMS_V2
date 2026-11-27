package cn.hbwms.web;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import java.nio.file.*;import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.hamcrest.Matchers.containsString;
@SpringBootTest(properties="app.logging.directory=target/test-logs")
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class LoginDemoIntegrationTest {
 @Autowired MockMvc mvc;
 @Autowired JdbcTemplate jdbc;
 private static Path dailyLog(String category) throws Exception {
  Path directory=Paths.get("target/test-logs");
  String prefix=category+"-"+java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"))+"-";
  Path latest=null;long latestModified=Long.MIN_VALUE;
  try(DirectoryStream<Path> files=Files.newDirectoryStream(directory,prefix+"*.log")){
   for(Path file:files){long modified=Files.getLastModifiedTime(file).toMillis();if(modified>latestModified){latest=file;latestModified=modified;}}
  }
  if(latest==null)throw new AssertionError("Daily log file was not created: "+prefix+"*.log");
  return latest;
 }
 @Test void loginPageShowsRoleChoices() throws Exception {
  mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("data-demo-user=\"operator\""))).andExpect(content().string(containsString("记住用户名"))).andExpect(content().string(containsString("toggle-password")));
 }
 @Test void allDemoRolesAuthenticateAndAuthenticatedLoginRedirects() throws Exception {
  String[][] accounts={{"admin","Admin@123456"},{"operator","Operator@123456"},{"viewer","Viewer@123456"}};
  for(String[] account:accounts){
   MockHttpSession session=(MockHttpSession)mvc.perform(formLogin().user(account[0]).password(account[1])).andExpect(redirectedUrl("/")).andReturn().getRequest().getSession(false);
   assertNotNull(session);mvc.perform(get("/").session(session)).andExpect(status().isOk()).andExpect(content().string(containsString("（"+account[0]+"）")));
   mvc.perform(get("/login").session(session)).andExpect(redirectedUrl("/"));
  }
 }
 @Test void failedLoginIsAuditedAndPasswordNeverLogged() throws Exception {
  long before=jdbc.queryForObject("SELECT COUNT(*) FROM HBW2_AUDIT WHERE action='登录失败' AND actor='admin'",Long.class);
  String secret="NeverPrintThisPassword_17";
  mvc.perform(formLogin().user("admin").password(secret)).andExpect(redirectedUrl("/login?error"));
  assertEquals(before+1,jdbc.queryForObject("SELECT COUNT(*) FROM HBW2_AUDIT WHERE action='登录失败' AND actor='admin'",Long.class).longValue());
  String text=new String(Files.readAllBytes(dailyLog("security")),StandardCharsets.UTF_8);
  assertTrue(text.contains("登录失败"));assertFalse(text.contains(secret));
 }
 @Test void logoutInvalidatesSessionAndRecordsAudit() throws Exception {
  MockHttpSession session=(MockHttpSession)mvc.perform(formLogin().user("operator").password("Operator@123456")).andReturn().getRequest().getSession(false);
  mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/login?logout"));assertTrue(session.isInvalid());
  assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM HBW2_AUDIT WHERE action='退出登录' AND actor='operator'",Long.class)>0);
  mvc.perform(get("/")).andExpect(status().is3xxRedirection());
 }
 @Test void realViewerSessionCannotMutate() throws Exception {
  MockHttpSession session=(MockHttpSession)mvc.perform(formLogin().user("viewer").password("Viewer@123456")).andReturn().getRequest().getSession(false);
  mvc.perform(post("/users/create").session(session).with(csrf())).andExpect(status().isForbidden());
  mvc.perform(get("/users").session(session)).andExpect(status().isForbidden());
 }
 @Test void log4j2BindingAndCorrelationWork() throws Exception {
  assertEquals("org.apache.logging.slf4j.Log4jLoggerFactory",org.slf4j.LoggerFactory.getILoggerFactory().getClass().getName());
  String requestId=mvc.perform(get("/login")).andExpect(status().isOk()).andReturn().getResponse().getHeader("X-Request-ID");
  assertNotNull(requestId);assertEquals(32,requestId.length());
  String requestLog=new String(Files.readAllBytes(dailyLog("request")),StandardCharsets.UTF_8);assertTrue(requestLog.contains(requestId));
  String unique="log4j2-error-probe-"+java.util.UUID.randomUUID();org.apache.logging.log4j.LogManager.getLogger(getClass()).error(unique);
  assertTrue(new String(Files.readAllBytes(dailyLog("error")),StandardCharsets.UTF_8).contains(unique));
 }
}
