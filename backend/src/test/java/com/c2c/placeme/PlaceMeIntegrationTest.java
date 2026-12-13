package com.c2c.placeme;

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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlaceMeIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = mapper.writeValueAsString(new LoginPayload(email, password));
        MvcResult res = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(blankOrNullString())))
                .andReturn();
        JsonNode node = mapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    @Test
    void healthEndpointIsUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")));
    }

    @Test
    void publicJobsListAndDetailAreAccessible() throws Exception {
        mvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));

        mvc.perform(get("/api/jobs/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", not(blankOrNullString())));
    }

    @Test
    void signupRejectsAdminEscalationAndValidatesInput() throws Exception {
        mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Hacker\",\"email\":\"hacker@c2c.io\",\"password\":\"secret123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Admin self-registration")));

        mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Short Pass\",\"email\":\"short@c2c.io\",\"password\":\"123\",\"role\":\"STUDENT\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("password")));
    }

    @Test
    void signupAndLoginFlowWorks() throws Exception {
        mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test Student\",\"email\":\"newstudent@c2c.io\",\"password\":\"pass1234\",\"role\":\"STUDENT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(blankOrNullString())))
                .andExpect(jsonPath("$.role", is("STUDENT")));

        mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Duplicate\",\"email\":\"newstudent@c2c.io\",\"password\":\"pass1234\",\"role\":\"STUDENT\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Email already registered")));

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"priya@c2c.io\",\"password\":\"wrongpass\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Invalid credentials")));
    }

    @Test
    void rbacAndJobApplicationWorkflowEndToEnd() throws Exception {
        String studentToken = loginAndGetToken("priya@c2c.io", "pass1234");
        String recruiterToken = loginAndGetToken("hr@infy.com", "pass1234");

        // Anonymous cannot post job -> 401
        mvc.perform(post("/api/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"QA\",\"company\":\"TestCo\"}"))
                .andExpect(status().isUnauthorized());

        // Student cannot post job -> 403
        mvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"QA\",\"company\":\"TestCo\"}"))
                .andExpect(status().isForbidden());

        // Recruiter posts job -> 200
        MvcResult createdJob = mvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Platform Engineer\",\"company\":\"C2C Labs\",\"description\":\"Cloud infra\",\"skills\":\"docker,java\",\"minCgpa\":7.0,\"ctcLakhs\":12}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Platform Engineer")))
                .andReturn();
        long newJobId = mapper.readTree(createdJob.getResponse().getContentAsString()).get("id").asLong();

        // Null jobId validation -> 400
        mvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("jobId")));

        // Recruiter cannot apply -> 403
        mvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + newJobId + "}"))
                .andExpect(status().isForbidden());

        // Student applies -> 200
        mvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + newJobId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("APPLIED")));

        // Duplicate apply rejected -> 400
        mvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + newJobId + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Already applied")));

        // Student checks mine
        mvc.perform(get("/api/applications/mine")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.job.id == " + newJobId + ")]", hasSize(1)));

        // Recruiter views applicants for job
        mvc.perform(get("/api/applications/job/" + newJobId)
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].student.email", is("priya@c2c.io")));
    }

    @Test
    void adminPermissionsInvalidTokenValidationAndCors() throws Exception {
        String adminToken = loginAndGetToken("admin@c2c.io", "admin123");

        // Admin can create jobs and inspect applicants, but cannot apply as a student
        MvcResult adminJob = mvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Admin Posted Role\",\"company\":\"C2C Corp\",\"minCgpa\":6.5,\"ctcLakhs\":8}"))
                .andExpect(status().isOk())
                .andReturn();
        long adminJobId = mapper.readTree(adminJob.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/applications/job/" + adminJobId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + adminJobId + "}"))
                .andExpect(status().isForbidden());

        // JobRequest validation rejects out-of-range CGPA and negative CTC
        mvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Bad CGPA\",\"company\":\"Test\",\"minCgpa\":12.0,\"ctcLakhs\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", not(blankOrNullString())));

        // Tampered JWT is treated as unauthenticated (401)
        mvc.perform(get("/api/applications/mine")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("Authentication required")));

        // CORS preflight allows configured frontend origin
        mvc.perform(options("/api/jobs")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        // Seeded Mentor account can login, view jobs, and is blocked from student/recruiter-only actions
        String mentorToken = loginAndGetToken("mentor@c2c.in", "pass1234");
        mvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + mentorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Mentor Job\",\"company\":\"Test\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + mentorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + adminJobId + "}"))
                .andExpect(status().isForbidden());
    }

    private record LoginPayload(String email, String password) {}
}
