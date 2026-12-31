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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Milestone4IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registerAndGetToken(String email, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"%s","email":"%s","password":"StrongPassword123!"}
                                """.formatted(name, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void generateProtectsFixedAndManualLockedItemsAcrossRegeneration() throws Exception {
        String token = registerAndGetToken("m4user@orbit.dev", "Scheduler User");
        LocalDate date = LocalDate.of(2026, 12, 31);

        // 1. Add fixed commitment (09:00 - 11:00)
        mockMvc.perform(post("/api/v1/scheduling/fixed-commitments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "College Lecture",
                                  "category": "FIXED",
                                  "daysOfWeek": "MON,TUE,WED,THU,FRI,SAT,SUN",
                                  "startTime": "09:00:00",
                                  "endTime": "11:00:00"
                                }
                                """))
                .andExpect(status().isCreated());

        // 2. Add an activity scheduled for date
        mockMvc.perform(post("/api/v1/activities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Solve OS PYQs",
                                  "scheduledDate": "%s",
                                  "estimatedMinutes": 60,
                                  "priority": "HIGH",
                                  "trackingType": "DURATION"
                                }
                                """.formatted(date)))
                .andExpect(status().isCreated());

        // 3. Generate daily schedule
        MvcResult genRes = mockMvc.perform(post("/api/v1/schedules/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"%s","strategy":"PRIORITY_FOCUSED"}
                                """.formatted(date)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.strategy").value("PRIORITY_FOCUSED"))
                .andExpect(jsonPath("$.conflicts").isEmpty())
                .andReturn();

        JsonNode items = objectMapper.readTree(genRes.getResponse().getContentAsString()).get("items");
        assertThat(items).hasSizeGreaterThanOrEqualTo(2);

        String activityItemId = null;
        for (JsonNode n : items) {
            if (n.get("title").asText().contains("Solve OS PYQs")) {
                activityItemId = n.get("id").asText();
            }
        }
        assertThat(activityItemId).isNotNull();

        // 4. User manually moves the item -> auto-locks it!
        mockMvc.perform(put("/api/v1/schedule-items/" + activityItemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"startTime":"14:00:00","endTime":"15:00:00"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locked").value(true))
                .andExpect(jsonPath("$.generatedBy").value("USER"));

        // 5. Regenerate -> manually moved item stays at 14:00-15:00!
        MvcResult regenRes = mockMvc.perform(post("/api/v1/schedules/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"%s","strategy":"BALANCED"}
                                """.formatted(date)))
                .andExpect(status().isOk())
                .andReturn();

        boolean foundLocked = false;
        for (JsonNode n : objectMapper.readTree(regenRes.getResponse().getContentAsString()).get("items")) {
            if (n.get("id").asText().equals(activityItemId)) {
                assertThat(n.get("startTime").asText()).startsWith("14:00");
                assertThat(n.get("locked").asBoolean()).isTrue();
                foundLocked = true;
            }
        }
        assertThat(foundLocked).isTrue();

        // 6. Weekly & monthly views work cleanly
        mockMvc.perform(get("/api/v1/schedules/weekly?start=" + date)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));

        mockMvc.perform(get("/api/v1/schedules/monthly?month=2026-12")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].scheduleDate").value("2026-12-31"));
    }
}

