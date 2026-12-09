package com.civicpulse.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.civicpulse.support.TestProperties;
import com.civicpulse.user.service.UserService;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * End-to-end API test against a REAL MySQL database (Flyway migrations are applied on startup).
 * Skipped unless CIVICPULSE_IT=true. Run:  docker compose up -d  &&  CIVICPULSE_IT=true mvn test -Dtest=ApiIntegrationTest
 * DB_PASSWORD (and optionally DB_URL / DB_USERNAME) must be available as environment variables or in .env.
 * Every run uses unique e-mail addresses, so it can be repeated against the same database.
 */
@EnabledIfEnvironmentVariable(named = "CIVICPULSE_IT", matches = "true")
@SpringBootTest(properties = {
        "civicpulse.jwt.secret=" + TestProperties.JWT_SECRET,
        "civicpulse.ai.enabled=false",
        "civicpulse.storage.local-root=./target/it-uploads"
})
class ApiIntegrationTest {

    private static final String PASSWORD = "Sup3rSecret!pw";

    @Autowired private WebApplicationContext context;
    @Autowired private UserService userService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.test";
    }

    private String register(String email) throws Exception {
        String body = """
                {"email":"%s","password":"%s","fullName":"Test Citizen","phone":"+91 9876543210"}""".formatted(email, PASSWORD);
        String response = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private String login(String email) throws Exception {
        String body = """
                {"email":"%s","password":"%s"}""".formatted(email, PASSWORD);
        String response = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private long createComplaint(String token) throws Exception {
        String json = """
                {"title":"Deep pothole on MG Road","description":"A very deep pothole near the bus stop causing accidents",
                 "latitude":12.295810,"longitude":76.639381,"addressText":"MG Road, Mysuru"}""";
        MockMultipartFile data = new MockMultipartFile("data", "", MediaType.APPLICATION_JSON_VALUE,
                json.getBytes(StandardCharsets.UTF_8));
        String response = mvc.perform(multipart("/api/v1/complaints").file(data)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.complaintNumber").value(org.hamcrest.Matchers.startsWith("CP-")))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    @Test
    void protectedEndpoints_requireAuthentication() throws Exception {
        mvc.perform(get("/api/v1/complaints/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
    }

    @Test
    void duplicateRegistration_isRejected() throws Exception {
        String email = uniqueEmail("dup");
        register(email);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s","fullName":"Again"}""".formatted(email, PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_RESOURCE"));
    }

    @Test
    void wrongPassword_isUnauthorized() throws Exception {
        String email = uniqueEmail("wrongpw");
        register(email);
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"not-the-password"}""".formatted(email)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void citizen_cannotAccessAnotherCitizensComplaint_orAdminEndpoints() throws Exception {
        String owner = register(uniqueEmail("owner"));
        String other = register(uniqueEmail("other"));
        long id = createComplaint(owner);

        mvc.perform(get("/api/v1/complaints/" + id).header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/complaints/" + id).header("Authorization", "Bearer " + other))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/analytics/summary").header("Authorization", "Bearer " + owner))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + owner))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullWorkflow_submitAssignAndTrackHistory() throws Exception {
        String citizenToken = register(uniqueEmail("flow"));
        long id = createComplaint(citizenToken);

        String adminEmail = uniqueEmail("admin");
        userService.createBootstrapAdmin(adminEmail, PASSWORD, "IT Admin");
        String adminToken = login(adminEmail);

        String departments = mvc.perform(get("/api/v1/departments").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long departmentId = ((Number) JsonPath.read(departments, "$[0].id")).longValue();

        mvc.perform(post("/api/v1/complaints/" + id + "/assignments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"departmentId":%d,"remarks":"Routing to the right team"}""".formatted(departmentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true));

        mvc.perform(get("/api/v1/complaints/" + id).header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"));

        String history = mvc.perform(get("/api/v1/complaints/" + id + "/history")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        int entries = JsonPath.read(history, "$.length()");
        assertThat(entries).isEqualTo(3); // SUBMITTED, UNDER_REVIEW, ASSIGNED

        // Withdrawal is no longer possible once assigned
        mvc.perform(post("/api/v1/complaints/" + id + "/withdraw")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));

        mvc.perform(get("/api/v1/analytics/summary").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").isNumber());
    }
}
