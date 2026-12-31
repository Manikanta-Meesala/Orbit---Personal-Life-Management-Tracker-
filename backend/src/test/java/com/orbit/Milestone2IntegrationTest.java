package com.orbit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Milestone2IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registerAndGetToken(String email, String name) throws Exception {
        String body = """
                {
                  "fullName": "%s",
                  "email": "%s",
                  "password": "StrongPassword123!"
                }
                """.formatted(name, email);
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void lifeAreasGoalsActivitiesHabitsAndDashboardIntegration() throws Exception {
        String tokenA = registerAndGetToken("m2userA@orbit.dev", "User Alpha");
        String tokenB = registerAndGetToken("m2userB@orbit.dev", "User Beta");
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

        // 1. Default 10 life areas seeded on registration
        MvcResult areasRes = mockMvc.perform(get("/api/v1/life-areas")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode areas = objectMapper.readTree(areasRes.getResponse().getContentAsString());
        assertThat(areas).hasSize(10);
        String learningAreaId = areas.get(0).get("id").asText();

        // 2. Create custom life area & verify cross-user isolation
        MvcResult customAreaRes = mockMvc.perform(post("/api/v1/life-areas")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Side Projects",
                                  "description": "Independent software builds",
                                  "icon": "code",
                                  "color": "#EC4899",
                                  "priority": 4
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Side Projects"))
                .andExpect(jsonPath("$.isDefault").value(false))
                .andReturn();
        String customAreaId = objectMapper.readTree(customAreaRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/life-areas/" + customAreaId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 3. Create goal with milestones and check auto-computed progress + prediction
        MvcResult goalRes = mockMvc.perform(post("/api/v1/goals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Master DBMS for GATE",
                                  "lifeAreaId": "%s",
                                  "horizon": "MONTHLY",
                                  "priority": "HIGH",
                                  "targetDate": "%s"
                                }
                                """.formatted(learningAreaId, today.plusDays(20))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.prediction.assessment").value("ON_TRACK"))
                .andReturn();
        String goalId = objectMapper.readTree(goalRes.getResponse().getContentAsString()).get("id").asText();

        MvcResult m1Res = mockMvc.perform(post("/api/v1/goals/" + goalId + "/milestones")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"ER Modeling & Normalization\",\"completed\":false}"))
                .andExpect(status().isCreated())
                .andReturn();
        String m1Id = objectMapper.readTree(m1Res.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/goals/" + goalId + "/milestones")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Transactions & Indexing\",\"completed\":false}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/v1/goals/" + goalId + "/milestones/" + m1Id)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"ER Modeling & Normalization\",\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));

        mockMvc.perform(get("/api/v1/goals/" + goalId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(50));

        // 4. Create activity with DURATION tracking and explicitly mark COMPLETED
        MvcResult actRes = mockMvc.perform(post("/api/v1/activities")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Study Normalization",
                                  "lifeAreaId": "%s",
                                  "goalId": "%s",
                                  "scheduledDate": "%s",
                                  "estimatedMinutes": 60,
                                  "priority": "HIGH",
                                  "trackingType": "DURATION",
                                  "targetValue": 60,
                                  "targetUnit": "minutes"
                                }
                                """.formatted(learningAreaId, goalId, today)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        String actId = objectMapper.readTree(actRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(patch("/api/v1/activities/" + actId + "/status")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\",\"actualMinutes\":55,\"achievedValue\":55}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.actualMinutes").value(55));

        // 5. Create habit & log completion + check streak
        MvcResult habitRes = mockMvc.perform(post("/api/v1/habits")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Read 20 minutes",
                                  "lifeAreaId": "%s",
                                  "habitType": "DURATION",
                                  "frequency": "DAILY",
                                  "targetValue": 20,
                                  "targetUnit": "min",
                                  "startDate": "%s"
                                }
                                """.formatted(learningAreaId, today.minusDays(1))))
                .andExpect(status().isCreated())
                .andReturn();
        String habitId = objectMapper.readTree(habitRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/habits/" + habitId + "/logs")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"logDate\":\"%s\",\"status\":\"COMPLETED\",\"value\":25}".formatted(today)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 6. Verify Dashboard reflects REAL DB metrics
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metrics.plannedActivities").value(1))
                .andExpect(jsonPath("$.metrics.completedActivities").value(1))
                .andExpect(jsonPath("$.metrics.plannedMinutes").value(60))
                .andExpect(jsonPath("$.metrics.actualMinutes").value(55))
                .andExpect(jsonPath("$.metrics.activeGoals").value(1))
                .andExpect(jsonPath("$.metrics.habitsTotal").value(1))
                .andExpect(jsonPath("$.metrics.habitsCompleted").value(1))
                .andExpect(jsonPath("$.upcomingDeadlines[0].title").value("Master DBMS for GATE"))
                .andExpect(jsonPath("$.todaySchedule[0].name").value("Study Normalization"));
    }
}
