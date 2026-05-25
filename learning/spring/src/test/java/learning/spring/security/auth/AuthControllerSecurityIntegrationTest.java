package learning.spring.security.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(classes = SecurityLearningTestApplication.class)
@AutoConfigureMockMvc
class AuthControllerSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void loginIssuesAccessAndRefreshTokens() throws Exception {
        MvcResult result = login("admin", "admin123");

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
        assertThat(data.get("tokenType").asText()).isEqualTo("Bearer");
        assertThat(data.get("accessToken").asText()).contains(".");
        assertThat(data.get("refreshToken").asText()).contains(".");
    }

    @Test
    void secureEndpointRequiresBearerTokenAndReadsSecurityContext() throws Exception {
        String accessToken = token(login("admin", "admin123"), "accessToken");

        mockMvc.perform(get("/api/v1/secure/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("admin"))
                .andExpect(jsonPath("$.data.authorities[?(@=='ROLE_ADMIN')]").exists())
                .andExpect(jsonPath("$.data.authorities[?(@=='USER_READ')]").exists());
    }

    @Test
    void secureEndpointRejectsAnonymousRequest() throws Exception {
        mockMvc.perform(get("/api/v1/secure/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        String body = """
                {
                  "username": "admin",
                  "password": "wrong"
                }
                """;

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("bad credentials"));
    }

    @Test
    void refreshTokenCanIssueNewTokenPair() throws Exception {
        String refreshToken = token(login("auditor", "audit123"), "refreshToken");
        String body = """
                {
                  "refreshToken": "%s"
                }
                """.formatted(refreshToken);

        mockMvc.perform(post("/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.accessToken").isString());
    }

    private MvcResult login(String username, String password) throws Exception {
        String body = """
                {
                  "username": "%s",
                  "password": "%s"
                }
                """.formatted(username, password);

        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
    }

    private String token(MvcResult result, String fieldName) throws Exception {
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("data").get(fieldName).asText();
    }
}
