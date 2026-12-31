package com.orbit;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Milestone8IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void analyticsMatchesRealDbAndExportsCsv() throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Analyst\",\"email\":\"m8@orbit.dev\",\"password\":\"StrongPassword123!\"}"))
                .andExpect(status().isCreated()).andReturn();
        String token = objectMapper.readTree(reg.getResponse().getContentAsString()).get("accessToken").asText();
        LocalDate today = LocalDate.now();

        mockMvc.perform(post("/api/v1/activities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"System Design Study","scheduledDate":"%s","estimatedMinutes":90,"actualMinutes":80,"status":"COMPLETED"}
                                """.formatted(today)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/fitness/sessions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"workoutDate":"%s","title":"Pull Day","durationMinutes":60}
                                """.formatted(today)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/analytics/daily?date=" + today)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plannedMinutes").value(90))
                .andExpect(jsonPath("$.actualMinutes").value(80))
                .andExpect(jsonPath("$.workoutMinutes").value(60));

        mockMvc.perform(get("/api/v1/analytics/weekly?start=" + today.minusDays(6))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActualMinutes").value(80))
                .andExpect(jsonPath("$.totalWorkoutMinutes").value(60))
                .andExpect(jsonPath("$.dailySeries.length()").value(7));

        MvcResult csvRes = mockMvc.perform(get("/api/v1/analytics/export?format=csv&from=" + today + "&to=" + today)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String csv = csvRes.getResponse().getContentAsString();
        assertThat(csv).contains("date,planned_activities,completed_activities,planned_minutes,actual_minutes");
        assertThat(csv).contains(today + ",1,1,90,80,60");
    }
}

