package com.gymmanagement.api.chat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:app_guide_public_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "auth.demo-seed.enabled=false",
        "auth.bootstrap-admin.enabled=false",
        "chatbot.ai.enabled=false"
})
@AutoConfigureMockMvc
class AppGuidePublicAccessTest {
    @Autowired MockMvc mvc;

    @Test
    void guestCanAskAboutPackagesWithoutLoginAndWithExpiredToken() throws Exception {
        var request = post("/api/v1/chatbot/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"Các gói tập đang bán là gì?\",\"history\":[]}");
        mvc.perform(request).andExpect(status().isOk())
                .andExpect(jsonPath("$.actions[0].routeKey").value("VIEW_PACKAGES"));
        mvc.perform(post("/api/v1/chatbot/messages")
                        .header("Authorization", "Bearer expired.invalid.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Gói tập nào rẻ nhất?\",\"history\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actions[0].routeKey").value("VIEW_PACKAGES"));
    }

    @Test
    void guestCannotReadPersonalPackageInformation() throws Exception {
        mvc.perform(post("/api/v1/chatbot/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Tôi còn bao nhiêu buổi PT?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseType").value("LOGIN_REQUIRED"))
                .andExpect(jsonPath("$.actions[0].routeKey").value("LOGIN"));
    }

    @Test
    void expiredTokenDoesNotOpenPrivateEndpoints() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/auth/me")
                        .header("Authorization", "Bearer expired.invalid.token"))
                .andExpect(status().isUnauthorized());
    }
}
