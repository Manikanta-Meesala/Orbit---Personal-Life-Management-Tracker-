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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Milestone5IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String register(String email, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"%s\",\"email\":\"%s\",\"password\":\"StrongPassword123!\"}"
                                .formatted(name, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void timerFitnessSleepWellnessAndSpiritualToggleIntegration() throws Exception {
        String tokenA = register("m5a@orbit.dev", "Athlete A");
        String tokenB = register("m5b@orbit.dev", "Athlete B");
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

        // 1. Server-backed timer: start -> duplicate rejected with 409 -> pause -> resume -> stop
        MvcResult startRes = mockMvc.perform(post("/api/v1/sessions/start")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Study DBMS\",\"plannedMinutes\":50}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RUNNING"))
                .andReturn();
        String sessionId = objectMapper.readTree(startRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/sessions/start")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Duplicate Timer\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACTIVE_SESSION_EXISTS"));

        mockMvc.perform(post("/api/v1/sessions/" + sessionId + "/pause")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"))
                .andExpect(jsonPath("$.interruptionCount").value(1));

        mockMvc.perform(post("/api/v1/sessions/" + sessionId + "/resume")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RUNNING"));

        mockMvc.perform(post("/api/v1/sessions/" + sessionId + "/stop")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("STOPPED"));

        // 2. Sleep record + real summary
        mockMvc.perform(post("/api/v1/sleep")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sleepDate": "%s",
                                  "bedtime": "%sT17:30:00Z",
                                  "wakeTime": "%sT01:00:00Z",
                                  "qualityRating": 4
                                }
                                """.formatted(today, today.minusDays(1), today)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.durationMinutes").value(450));

        // 3. Fitness exercise + session + automatic PR detection
        MvcResult exRes = mockMvc.perform(post("/api/v1/fitness/exercises")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bench Press\",\"muscleGroup\":\"Chest\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String exerciseId = objectMapper.readTree(exRes.getResponse().getContentAsString()).get("id").asText();

        MvcResult wsRes = mockMvc.perform(post("/api/v1/fitness/sessions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workoutDate\":\"%s\",\"title\":\"Push Day\",\"muscleGroup\":\"Chest\",\"durationMinutes\":75}".formatted(today)))
                .andExpect(status().isCreated())
                .andReturn();
        String wsId = objectMapper.readTree(wsRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/fitness/sessions/" + wsId + "/sets")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exerciseId\":\"%s\",\"reps\":8,\"weightKg\":60}".formatted(exerciseId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pr").value(true));

        mockMvc.perform(post("/api/v1/fitness/sessions/" + wsId + "/sets")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exerciseId\":\"%s\",\"reps\":8,\"weightKg\":55}".formatted(exerciseId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pr").value(false));

        // 4. Private journal isolation
        MvcResult jRes = mockMvc.perform(post("/api/v1/wellness/journal")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"entryDate\":\"%s\",\"title\":\"Private Note\",\"content\":\"Personal thoughts\"}".formatted(today)))
                .andExpect(status().isCreated())
                .andReturn();
        String journalId = objectMapper.readTree(jRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/wellness/journal/" + journalId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 5. Spiritual module respects toggle -> 403 when disabled
        mockMvc.perform(put("/api/v1/users/modules")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modules\":{\"spiritual\":false}}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/wellness/spiritual")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("MODULE_DISABLED"));

        // 6. Book reading auto-increments pagesRead
        MvcResult bRes = mockMvc.perform(post("/api/v1/wellness/books")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Clean Architecture\",\"author\":\"Robert Martin\",\"totalPages\":300}"))
                .andExpect(status().isCreated())
                .andReturn();
        String bookId = objectMapper.readTree(bRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/wellness/books/" + bookId + "/sessions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionDate\":\"%s\",\"pagesRead\":25,\"durationMinutes\":40}".formatted(today)))
                .andExpect(status().isCreated());

        // 7. Dashboard reflects real sleep (7.5h) & workout (75m)
        JsonNode summary = objectMapper.readTree(mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(summary.get("metrics").get("sleepHoursLastNight").asDouble()).isEqualTo(7.5);
        assertThat(summary.get("metrics").get("workoutMinutesToday").asInt()).isEqualTo(75);
    }
}

