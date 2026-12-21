package com.payflow.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.user.Role;
import com.payflow.user.RoleName;
import com.payflow.user.RoleRepository;
import com.payflow.user.User;
import com.payflow.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthenticationIntegrationTest {
    private static final String PASSWORD = "CorrectHorseBatteryStaple2026";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void publicRegistrationAlwaysCreatesEmployeeAndDoesNotExposeCredentials() throws Exception {
        String email = uniqueEmail("public");
        String payload = """
                {"email":"%s","password":"%s","fullName":"Public User","roles":["ADMIN","HR"]}
                """.formatted(email, PASSWORD);

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.roles[0]").value("EMPLOYEE"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(not(containsString(PASSWORD))));

        User saved = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(saved.getRoles()).extracting(Role::getName).containsExactly(RoleName.EMPLOYEE);
        assertThat(saved.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, saved.getPasswordHash())).isTrue();
    }

    @Test
    void loginReturnsJwtAndInvalidCredentialsReturnGenericUnauthorizedResponse() throws Exception {
        String email = registerEmployee("login");

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(3600))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(not(containsString(PASSWORD))));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, "IncorrectPassword2026")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void onlyAdminCanCreateHrAccountsAndRoleRoutesAreEnforced() throws Exception {
        String employeeEmail = registerEmployee("role-employee");
        String employeeToken = login(employeeEmail, PASSWORD);

        mockMvc.perform(get("/api/admin/hr-users").header("Authorization", bearer(employeeToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/hr-users").contentType(MediaType.APPLICATION_JSON)
                        .content(hrJson(uniqueEmail("no-auth"))))
                .andExpect(status().isUnauthorized());

        String adminEmail = createAdmin("admin");
        String adminToken = login(adminEmail, PASSWORD);
        String hrEmail = uniqueEmail("hr");
        mockMvc.perform(post("/api/admin/hr-users").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(hrJson(hrEmail)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles[0]").value("HR"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        User savedHr = userRepository.findByEmailIgnoreCase(hrEmail).orElseThrow();
        assertThat(savedHr.getRoles()).extracting(Role::getName).containsExactly(RoleName.HR);
        assertThat(passwordEncoder.matches(PASSWORD, savedHr.getPasswordHash())).isTrue();

        String hrToken = login(hrEmail, PASSWORD);
        mockMvc.perform(post("/api/admin/hr-users").header("Authorization", bearer(hrToken))
                        .contentType(MediaType.APPLICATION_JSON).content(hrJson(uniqueEmail("hr-escalation"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/hr/probe").header("Authorization", bearer(employeeToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/hr/probe").header("Authorization", bearer(hrToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/employee/probe").header("Authorization", bearer(employeeToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateRegistrationReturnsConflict() throws Exception {
        String email = registerEmployee("duplicate");
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An account with this email already exists"));
    }

    @Test
    void registrationRejectsPasswordsBeyondBcryptByteLimit() throws Exception {
        String password = "😀".repeat(19);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(uniqueEmail("long-password"), password)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").value("Password must not exceed 72 UTF-8 bytes"));
    }

    @Test
    void corsAllowsConfiguredReactOrigin() throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    private String registerEmployee(String prefix) throws Exception {
        String email = uniqueEmail(prefix);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, PASSWORD)))
                .andExpect(status().isCreated());
        return email;
    }

    private String createAdmin(String prefix) {
        String email = uniqueEmail(prefix);
        Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
        User user = new User(email, passwordEncoder.encode(PASSWORD), "Test Administrator");
        user.addRole(adminRole);
        userRepository.saveAndFlush(user);
        return email;
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, password)))
                .andExpect(status().isOk()).andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("accessToken").asText();
    }

    private String registerJson(String email, String password) {
        return """
                {"email":"%s","password":"%s","fullName":"Test User"}
                """.formatted(email, password);
    }

    private String loginJson(String email, String password) {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
    }

    private String hrJson(String email) {
        return """
                {"email":"%s","password":"%s","fullName":"Test HR","roles":["ADMIN"]}
                """.formatted(email, PASSWORD);
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.test";
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
