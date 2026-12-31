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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Milestone6And7IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String register(String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Sync Learner\",\"email\":\"%s\",\"password\":\"StrongPassword123!\"}".formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void revisionRecommendationsPushAndIdempotentSyncFlow() throws Exception {
        String token = register("m67@orbit.dev");

        // 1. Create roadmap + topic so we can test revision & recommendations
        MvcResult rmRes = mockMvc.perform(post("/api/v1/roadmaps")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Operating Systems\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String roadmapId = objectMapper.readTree(rmRes.getResponse().getContentAsString()).get("id").asText();

        MvcResult phRes = mockMvc.perform(post("/api/v1/roadmaps/" + roadmapId + "/phases")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Phase 1\"}"))
                .andExpect(status().isCreated()).andReturn();
        String phaseId = objectMapper.readTree(phRes.getResponse().getContentAsString()).get("id").asText();

        MvcResult subRes = mockMvc.perform(post("/api/v1/phases/" + phaseId + "/subjects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Process Scheduling\"}"))
                .andExpect(status().isCreated()).andReturn();
        String subjectId = objectMapper.readTree(subRes.getResponse().getContentAsString()).get("id").asText();

        MvcResult topicRes = mockMvc.perform(post("/api/v1/subjects/" + subjectId + "/topics")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"CPU Scheduling\",\"estimatedMinutes\":60}"))
                .andExpect(status().isCreated()).andReturn();
        String topicId = objectMapper.readTree(topicRes.getResponse().getContentAsString()).get("id").asText();

        // 2. Record revision & practice accuracy
        mockMvc.perform(post("/api/v1/revision/records")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topicId\":\"%s\",\"revisedDate\":\"%s\",\"confidenceRating\":2,\"durationMinutes\":20}"
                                .formatted(topicId, LocalDate.now().minusDays(2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.intervalDays").value(1));

        mockMvc.perform(get("/api/v1/revision/due")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(post("/api/v1/practice/records")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topicId\":\"%s\",\"practiceType\":\"PYQ\",\"totalQuestions\":20,\"correctAnswers\":15,\"incorrectAnswers\":5,\"durationMinutes\":30}"
                                .formatted(topicId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accuracyPercent").value(75.0));

        // 3. Rule-based recommendations cite real DB reasons & accept/reject cleanly
        JsonNode recs = objectMapper.readTree(mockMvc.perform(post("/api/v1/recommendations/refresh")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(recs.size()).isGreaterThanOrEqualTo(2);
        String recId = recs.get(0).get("id").asText();

        mockMvc.perform(post("/api/v1/recommendations/" + recId + "/accept")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // 4. Web Push subscription registration
        mockMvc.perform(post("/api/v1/notifications/push-subscriptions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"endpoint\":\"https://push.example.com/abc123\",\"p256dhKey\":\"p256\",\"authKey\":\"auth\"}"))
                .andExpect(status().isCreated());

        // 5. Offline Sync idempotency: same clientOpId twice -> APPLIED then DUPLICATE
        UUID opId = UUID.randomUUID();
        String syncBody = """
                {
                  "operations": [
                    {
                      "clientOpId": "%s",
                      "entityType": "ACTIVITY",
                      "operation": "COMPLETE",
                      "payloadJson": "{}"
                    }
                  ]
                }
                """.formatted(opId);

        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(syncBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].status").value("APPLIED"));

        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(syncBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].status").value("DUPLICATE"));
    }
}

