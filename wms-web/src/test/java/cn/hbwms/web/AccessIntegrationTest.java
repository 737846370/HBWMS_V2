package cn.hbwms.web;

import cn.hbwms.core.access.AccessStore;
import cn.hbwms.core.support.Ids;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="app.logging.directory=target/test-logs")
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class AccessIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired AccessStore store;

    @Test
    void managementListsOpenEditorsAndUserCanBeUpdatedAndDeleted() throws Exception {
        String username = "test_" + Ids.next().substring(0, 10);
        mvc.perform(get("/users").param("mode", "new").with(user("admin")))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("/users/create")));
        mvc.perform(post("/users/create").with(user("admin")).with(csrf())
            .param("username", username).param("displayName", "原始账号")
            .param("password", "Initial@12345").param("role", "VIEWER")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/users").param("q", username).param("username", username).param("mode", "edit").with(user("admin")))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("/users/update")));
        mvc.perform(post("/users/update").with(user("admin")).with(csrf())
            .param("username", username).param("displayName", "修改后的账号").param("roles", "VIEWER", "OPERATOR"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(get("/users").param("q", username).with(user("admin")))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("修改后的账号")));
        mvc.perform(post("/users/delete").with(user("admin")).with(csrf()).param("username", username))
            .andExpect(status().is3xxRedirection());
        mvc.perform(get("/users").param("q", username).with(user("admin")))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("未找到匹配的用户")));
        mvc.perform(get("/roles").param("code", "VIEWER").param("mode", "edit").with(user("admin")))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("/roles/save")));
        mvc.perform(get("/menus").param("mode", "new").with(user("admin")))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("/menus/save")));
    }

    @Test
    void roleAndMenuChangesApplyToRequestsAndSidebar() throws Exception {
        String code = "TEST_" + Ids.next().substring(0, 10).toUpperCase(java.util.Locale.ROOT);
        String username = "test_" + Ids.next().substring(0, 10);
        String audits = store.entries().stream().filter(e -> "AUDITS".equals(e.feature)).findFirst().get().id;
        mvc.perform(get("/menus").with(user("admin"))).andExpect(status().isOk());
        mvc.perform(get("/roles").with(user("admin"))).andExpect(status().isOk());
        mvc.perform(post("/menus/save").with(user("admin")).with(csrf())
            .param("name", "测试目录").param("position", "100")).andExpect(status().is3xxRedirection());
        String folder = store.entries().stream().filter(e -> "测试目录".equals(e.name)).findFirst().get().id;
        mvc.perform(get("/menus").param("id", folder).with(user("admin")))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("确定保存此菜单的修改？")));
        mvc.perform(post("/menus/delete").with(user("admin")).with(csrf()).param("id", folder))
            .andExpect(status().is3xxRedirection());
        mvc.perform(post("/roles/save").with(user("admin")).with(csrf())
            .param("code", code).param("name", "测试角色").param("menus", audits)).andExpect(status().is3xxRedirection());
        mvc.perform(post("/users/create").with(user("admin")).with(csrf())
            .param("username", username).param("displayName", "测试库管")
            .param("password", "Initial@12345").param("role", code)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/audits").with(user(username))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("操作审计")));
        mvc.perform(get("/settings").with(user(username))).andExpect(status().isForbidden());
        mvc.perform(get("/tasks").with(user(username))).andExpect(status().isForbidden());
        mvc.perform(get("/api/summary").with(user(username))).andExpect(status().isForbidden());
        mvc.perform(post("/users/{username}/roles", username).with(user("admin")).with(csrf()).param("roles", code, "VIEWER"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(get("/").with(user(username))).andExpect(status().isOk());
        mvc.perform(post("/users/{username}/roles", username).with(user("admin")).with(csrf()).param("roles", code))
            .andExpect(status().is3xxRedirection());
        mvc.perform(post("/roles/save").with(user("admin")).with(csrf()).param("code", code).param("name", "测试角色"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(get("/audits").with(user(username))).andExpect(status().isForbidden());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void sidebarRendersThirdLevelAndKeepsActiveBranchOpen() throws Exception {
        AccessStore.Entry audit = store.entries().stream()
            .filter(entry -> "AUDITS".equals(entry.feature)).findFirst().get();
        String subfolder = store.saveMenu("", "审计查询", audit.parent, null, 10);
        store.saveMenu(audit.id, audit.name, subfolder, audit.feature, audit.position);

        String html = mvc.perform(get("/audits").with(user("viewer"))).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        org.junit.jupiter.api.Assertions.assertTrue(java.util.regex.Pattern.compile(
            "<details[^>]*\\bopen[^>]*>\\s*<summary[^>]*sidebar-level-2[^>]*>审计查询</summary>").matcher(html).find());
        org.junit.jupiter.api.Assertions.assertTrue(java.util.regex.Pattern.compile(
            "<a[^>]*sidebar-level-3 selected[^>]*href=\"/audits\"[^>]*aria-current=\"page\"").matcher(html).find());
        org.junit.jupiter.api.Assertions.assertTrue(java.util.regex.Pattern.compile(
            "<nav class=\"menu-breadcrumb\"[^>]*>\\s*<ol>\\s*<li>系统管理</li>\\s*<li>审计查询</li>\\s*<li aria-current=\"page\">操作审计</li>")
            .matcher(html).find());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void userCanManageOwnAvatarFromHeader() throws Exception {
        mvc.perform(get("/profile/avatar")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/profile/avatar").with(user("viewer"))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"header-account\"")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("data-avatar-preview")));
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        MockMultipartFile upload = new MockMultipartFile("image", "avatar.png", "image/png", output.toByteArray());
        mvc.perform(multipart("/profile/avatar").file(upload).with(user("viewer"))).andExpect(status().isForbidden());
        byte[] originalAdminAvatar = store.avatar("admin");
        mvc.perform(multipart("/profile/avatar").file(upload).param("username", "admin")
            .with(user("viewer")).with(csrf())).andExpect(redirectedUrl("/profile/avatar"));
        org.junit.jupiter.api.Assertions.assertNotNull(store.avatar("viewer"));
        assertArrayEquals(originalAdminAvatar, store.avatar("admin"));
        mvc.perform(post("/profile/avatar/reset").with(user("viewer")).with(csrf()))
            .andExpect(redirectedUrl("/profile/avatar"));
        org.junit.jupiter.api.Assertions.assertNull(store.avatar("viewer"));
    }

    @Test
    void avatarUploadAndReset() throws Exception {
        byte[] fallback = mvc.perform(get("/avatars/viewer").with(user("viewer")))
            .andExpect(status().isOk()).andExpect(content().contentType("image/png"))
            .andReturn().getResponse().getContentAsByteArray();
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(image, "png", bytes);
        MockMultipartFile upload = new MockMultipartFile("image", "test.png", "image/png", bytes.toByteArray());
        String username = "test_" + Ids.next().substring(0, 10);
        mvc.perform(multipart("/users/create").file(upload).with(user("admin")).with(csrf())
            .param("username", username).param("displayName", "带头像的新账号")
            .param("password", "Initial@12345").param("role", "VIEWER"))
            .andExpect(status().is3xxRedirection());
        byte[] createdAvatar = store.avatar(username);
        org.junit.jupiter.api.Assertions.assertNotNull(createdAvatar);
        image.setRGB(16, 16, java.awt.Color.RED.getRGB());
        ByteArrayOutputStream changed = new ByteArrayOutputStream();
        ImageIO.write(image, "png", changed);
        mvc.perform(multipart("/users/update")
            .file(new MockMultipartFile("image", "changed.png", "image/png", changed.toByteArray()))
            .with(user("admin")).with(csrf()).param("username", username)
            .param("displayName", "带头像的账号").param("roles", "VIEWER"))
            .andExpect(status().is3xxRedirection());
        org.junit.jupiter.api.Assertions.assertFalse(java.util.Arrays.equals(createdAvatar, store.avatar(username)));
        mvc.perform(multipart("/users/viewer/avatar").file(upload).with(user("admin")).with(csrf()))
            .andExpect(status().is3xxRedirection());
        byte[] uploaded = mvc.perform(get("/avatars/viewer").with(user("viewer"))).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray();
        assertNotEquals(fallback.length, uploaded.length);
        mvc.perform(post("/users/viewer/avatar/reset").with(user("admin")).with(csrf()))
            .andExpect(status().is3xxRedirection());
        assertArrayEquals(fallback, mvc.perform(get("/avatars/viewer").with(user("viewer"))).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray());
    }
}