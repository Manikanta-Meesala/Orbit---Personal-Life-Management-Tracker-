package com.orbit.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullAuthPreferencesAndDashboardFlow() throws Exception {
        // 1. Protected endpoint rejects unauthenticated calls
        mockMvc.perform(get("/api/v1/dashboard/summary"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        // 2. Register user
        String registerBody = """
                {
                  "fullName": "Arjun Nair",
                  "email": "Arjun@Orbit.dev",
                  "password": "StrongPassword123!"
                }
                """;
        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("arjun@orbit.dev"))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String accessToken = regJson.get("accessToken").asText();
        Cookie refreshCookie1 = regResult.getResponse().getCookie("orbit_refresh_token");
        assertThat(refreshCookie1).isNotNull();
        assertThat(refreshCookie1.isHttpOnly()).isTrue();

        // 3. Duplicate registration rejected with 409
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_EXISTS"));

        // 4. Default preferences include Asia/Kolkata timezone
        mockMvc.perform(get("/api/v1/users/preferences")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.clockFormat").value("12H"))
                .andExpect(jsonPath("$.themeMode").value("SYSTEM"));

        // 5. Update preferences & toggle optional spiritual module off
        String prefsBody = """
                {
                  "timezone": "Asia/Kolkata",
                  "dateFormat": "DD MMM YYYY",
                  "clockFormat": "24H",
                  "themeMode": "DARK",
                  "accentColor": "indigo",
                  "defaultStudyMinutes": 45,
                  "defaultBreakMinutes": 10,
                  "dailyStartTime": "06:30:00",
                  "dailyEndTime": "22:30:00",
                  "weeklyRestDays": "SUNDAY",
                  "notificationsEnabled": false,
                  "aiProcessingConsent": false
                }
                """;
        mockMvc.perform(put("/api/v1/users/preferences")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prefsBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clockFormat").value("24H"))
                .andExpect(jsonPath("$.themeMode").value("DARK"))
                .andExpect(jsonPath("$.defaultStudyMinutes").value(45));

        mockMvc.perform(put("/api/v1/users/modules")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modules\":{\"spiritual\":false}}"))
                .andExpect(status().isOk());

        // 6. Dashboard summary returns real DB state with zero fake activities
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Arjun Nair"))
                .andExpect(jsonPath("$.timezone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.enabledModuleCount").value(13))
                .andExpect(jsonPath("$.metrics.plannedActivities").value(0))
                .andExpect(jsonPath("$.metrics.activeRoadmaps").value(0));

        // 7. Refresh token rotates cleanly
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();
        Cookie refreshCookie2 = refreshResult.getResponse().getCookie("orbit_refresh_token");
        assertThat(refreshCookie2).isNotNull();
        assertThat(refreshCookie2.getValue()).isNotEqualTo(refreshCookie1.getValue());

        // 8. Reusing old revoked refresh token triggers replay protection
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie1))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_REUSED"));

        // 9. Newer token is also revoked after replay detection
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie2))
                .andExpect(status().isUnauthorized());
    }
}

