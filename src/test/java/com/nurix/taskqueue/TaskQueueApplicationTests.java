package com.nurix.taskqueue;

import com.nurix.taskqueue.dto.JobRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TaskQueueApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void contextLoads() {
    }

    @Test
    void shouldSubmitJobSuccessfully() throws Exception {
        JobRequest request = new JobRequest();
        request.setType("TEST_JOB");
        request.setPayload("{\"key\":\"value\"}");

        mockMvc.perform(post("/api/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void shouldFailValidationWhenTypeIsMissing() throws Exception {
        JobRequest request = new JobRequest();
        request.setPayload("{\"key\":\"value\"}");

        mockMvc.perform(post("/api/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));
    }

    @Test
    void shouldEnforceRateLimit() throws Exception {
        JobRequest request = new JobRequest();
        request.setType("RATE_LIMIT_TEST");
        request.setPayload("{}");
        String json = objectMapper.writeValueAsString(request);

        // Consume all tokens (10)
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/jobs")
                    .header("X-User-ID", "test-user")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json))
                    .andExpect(status().isOk());
        }

        // 11th request should fail
        mockMvc.perform(post("/api/jobs")
                .header("X-User-ID", "test-user")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest()) // GlobalExceptionHandler maps RuntimeException to 400
                .andExpect(jsonPath("$.message").value("Rate limit exceeded"));
    }
}
