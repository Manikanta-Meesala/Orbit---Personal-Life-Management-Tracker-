package com.orbit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Milestone3IntegrationTest {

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
    void importParseDuplicateWarningCommitAndTopicProgressFlow() throws Exception {
        String tokenA = registerAndGetToken("m3userA@orbit.dev", "Learner A");
        String tokenB = registerAndGetToken("m3userB@orbit.dev", "Learner B");

        String mdContent = """
                # Phase 1: Foundations
                ## Algorithms
                - Sorting & Searching (90m) [practice]
                - Dynamic Programming (3h)
                """;

        // 1. Upload markdown file via multipart
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "dsa-roadmap.md",
                "text/markdown",
                mdContent.getBytes(StandardCharsets.UTF_8)
        );

        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/documents/upload")
                        .file(file)
                        .param("roadmapName", "DSA Mastery")
                        .param("category", "CS Fundamentals")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.extractionStatus").value("PREVIEW_READY"))
                .andExpect(jsonPath("$.duplicateDetected").value(false))
                .andReturn();

        JsonNode docNode = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        String docId = docNode.get("id").asText();
        assertThat(docNode.get("sha256Hash").asText()).hasSize(64);

        // 2. Uploading identical file triggers duplicate warning (never overwrites)
        mockMvc.perform(multipart("/api/v1/documents/upload")
                        .file(file)
                        .param("roadmapName", "DSA Mastery Copy")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.duplicateDetected").value(true));

        // 3. Cross-user isolation on preview
        mockMvc.perform(get("/api/v1/documents/" + docId + "/preview")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 4. Commit preview to brand-new roadmap (never auto-completes imported topics!)
        MvcResult commitRes = mockMvc.perform(post("/api/v1/documents/" + docId + "/commit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priority\":\"HIGH\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roadmap.name").value("DSA Mastery"))
                .andExpect(jsonPath("$.roadmap.progressPercent").value(0))
                .andExpect(jsonPath("$.roadmap.topicCount").value(2))
                .andExpect(jsonPath("$.roadmap.completedTopicCount").value(0))
                .andReturn();

        JsonNode tree = objectMapper.readTree(commitRes.getResponse().getContentAsString());
        String roadmapId = tree.get("roadmap").get("id").asText();
        String firstTopicId = tree.get("phases").get(0).get("subjects").get(0).get("topics").get(0).get("id").asText();
        String firstTopicStatus = tree.get("phases").get(0).get("subjects").get(0).get("topics").get(0).get("status").asText();
        assertThat(firstTopicStatus).isEqualTo("NOT_STARTED");

        // 5. Update topic progress -> roadmap rollup updates to 50%
        mockMvc.perform(put("/api/v1/topics/" + firstTopicId + "/progress")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\",\"actualMinutes\":95,\"notes\":\"Solved 15 problems\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get("/api/v1/roadmaps/" + roadmapId + "/tree")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roadmap.progressPercent").value(50))
                .andExpect(jsonPath("$.roadmap.completedTopicCount").value(1))
                .andExpect(jsonPath("$.roadmap.actualMinutes").value(95));

        // 6. Dashboard reflects real activeRoadmaps count == 1
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metrics.activeRoadmaps").value(1));
    }
}

