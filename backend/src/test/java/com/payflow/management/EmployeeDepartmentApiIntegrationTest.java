package com.payflow.management;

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

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EmployeeDepartmentApiIntegrationTest {
    private static final String PASSWORD = "ManagementTestPassword2026";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void departmentAndEmployeeCrudUsesDtoResponsesAndPreservesRelationships() throws Exception {
        String adminToken = tokenFor(createAccount(RoleName.ADMIN, "crud-admin"));
        Long departmentId = createDepartment(adminToken, "ENG", "Engineering");
        mockMvc.perform(get("/api/departments/{id}", departmentId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Engineering"));

        Long employeeId = createEmployee(adminToken, "EMP-CRUD", "Ada", "Lovelace", "ada-crud@example.test",
                departmentId, null, "95000.25");
        mockMvc.perform(get("/api/employees/{id}", employeeId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeCode").value("EMP-CRUD"))
                .andExpect(jsonPath("$.departmentId").value(departmentId))
                .andExpect(jsonPath("$.baseSalary").value(95000.25))
                .andExpect(jsonPath("$.department").doesNotExist());

        mockMvc.perform(put("/api/employees/{id}", employeeId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson("EMP-CRUD", "Ada", "Byron", "ada-crud@example.test", departmentId, null, "99000.00")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.lastName").value("Byron"));
        mockMvc.perform(put("/api/departments/{id}", departmentId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(departmentJson("ENG", "Platform Engineering", true)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Platform Engineering"));

        mockMvc.perform(delete("/api/departments/{id}", departmentId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Department cannot be deleted while employees are assigned to it"));
        mockMvc.perform(delete("/api/employees/{id}", employeeId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/employees/{id}", employeeId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/departments/{id}", departmentId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/departments/{id}", departmentId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateCodesAndDepartmentNamesConflictAndInvalidInputsAreRejected() throws Exception {
        String adminToken = tokenFor(createAccount(RoleName.ADMIN, "validation-admin"));
        Long departmentId = createDepartment(adminToken, "OPS", "Operations");
        mockMvc.perform(post("/api/departments").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(departmentJson("OPS2", " operations ", true)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Department name already exists"));

        createEmployee(adminToken, "EMP-DUP", "First", "Record", "first@example.test", departmentId, null, "50000.00");
        mockMvc.perform(post("/api/employees").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson(" emp-dup ", "Second", "Record", "second@example.test", departmentId, null, "50000.00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Employee code already exists"));

        mockMvc.perform(post("/api/employees").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"employeeCode\":\"BAD\",\"firstName\":\"Bad\",\"lastName\":\"Input\",\"email\":\"invalid\",\"hireDate\":\"2030-01-01\",\"status\":\"ACTIVE\",\"baseSalary\":-1,\"departmentId\":%d}", departmentId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.baseSalary").exists());
    }

    @Test
    void employeeSearchFiltersByNameEmailCodeDepartmentAndSupportsPaginationAndSorting() throws Exception {
        String adminToken = tokenFor(createAccount(RoleName.ADMIN, "search-admin"));
        Long engineeringId = createDepartment(adminToken, "SEARCH-ENG", "Search Engineering");
        Long hrDepartmentId = createDepartment(adminToken, "SEARCH-HR", "Search HR");
        createEmployee(adminToken, "EMP-A01", "Ada", "Lovelace", "ada@example.test", engineeringId, null, "80000.00");
        createEmployee(adminToken, "EMP-A02", "Ada", "Byron", "ada.byron@example.test", engineeringId, null, "90000.00");
        createEmployee(adminToken, "EMP-H01", "Grace", "Hopper", "grace@example.test", hrDepartmentId, null, "85000.00");

        mockMvc.perform(get("/api/employees").param("name", "ADA").param("size", "10")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(2));
        mockMvc.perform(get("/api/employees").param("email", "byron@example").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].employeeCode").value("EMP-A02"));
        mockMvc.perform(get("/api/employees").param("employeeCode", "a01").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1));
        mockMvc.perform(get("/api/employees").param("departmentId", engineeringId.toString())
                        .param("page", "0").param("size", "1").param("sort", "baseSalary,desc")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].employeeCode").value("EMP-A02"))
                .andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.totalPages").value(2));
        mockMvc.perform(get("/api/employees").param("q", "grace hopper").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void adminAndHrCanManageWhileEmployeesCanOnlyViewTheirLinkedProfile() throws Exception {
        String adminToken = tokenFor(createAccount(RoleName.ADMIN, "permission-admin"));
        String hrToken = tokenFor(createAccount(RoleName.HR, "permission-hr"));
        String employeeEmail = createAccount(RoleName.EMPLOYEE, "permission-employee");
        String employeeToken = tokenFor(employeeEmail);

        Long departmentId = createDepartment(hrToken, "PERM", "Permissions");
        Long employeeId = createEmployee(hrToken, "EMP-OWN", "Profile", "Owner", employeeEmail,
                departmentId, findUserId(employeeEmail), "61000.00");

        mockMvc.perform(get("/api/employees/me").header("Authorization", bearer(employeeToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(employeeId))
                .andExpect(jsonPath("$.email").value(employeeEmail));
        mockMvc.perform(get("/api/employees/{id}", employeeId).header("Authorization", bearer(employeeToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/employees").header("Authorization", bearer(employeeToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/departments").header("Authorization", bearer(employeeToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/departments/{id}", departmentId).header("Authorization", bearer(employeeToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/employees/{id}", employeeId).header("Authorization", bearer(hrToken)))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/employees/{id}", employeeId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(employeeJson("EMP-OWN", "Profile", "Owner",
                                employeeEmail, departmentId, findUserId(employeeEmail), "62000.00")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.baseSalary").value(62000.00));
        mockMvc.perform(delete("/api/employees/{id}", employeeId).header("Authorization", bearer(hrToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/departments/{id}", departmentId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
    }

    @Test
    void pagingCapsPageSizeAndRejectsUnsupportedSortFields() throws Exception {
        String adminToken = tokenFor(createAccount(RoleName.ADMIN, "paging-admin"));
        mockMvc.perform(get("/api/departments").param("size", "1000").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.size").value(100));
        mockMvc.perform(get("/api/employees").param("sort", "passwordHash,asc")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.sort").value(containsString("not supported")));
    }

    private Long createDepartment(String token, String code, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/departments").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(departmentJson(code, name, true)))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long createEmployee(String token, String code, String firstName, String lastName, String email,
                                Long departmentId, Long userId, String salary) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/employees").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson(code, firstName, lastName, email, departmentId, userId, salary)))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private String createAccount(RoleName roleName, String prefix) {
        String email = uniqueEmail(prefix);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = new User(email, passwordEncoder.encode(PASSWORD), prefix);
        user.addRole(role);
        userRepository.saveAndFlush(user);
        return email;
    }

    private String tokenFor(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"email\":\"%s\",\"password\":\"%s\"}", email, PASSWORD)))
                .andExpect(status().isOk()).andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("accessToken").asText();
    }

    private Long findUserId(String email) {
        return userRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
    }

    private String departmentJson(String code, String name, boolean active) {
        return String.format("{\"code\":\"%s\",\"name\":\"%s\",\"description\":\"Test department\",\"active\":%s}",
                code, name, active);
    }

    private String employeeJson(String code, String firstName, String lastName, String email,
                                Long departmentId, Long userId, String salary) {
        String userField = userId == null ? "" : ",\"userId\":" + userId;
        return String.format("{\"employeeCode\":\"%s\",\"firstName\":\"%s\",\"lastName\":\"%s\",\"email\":\"%s\",\"hireDate\":\"2024-01-15\",\"status\":\"ACTIVE\",\"baseSalary\":%s,\"departmentId\":%d%s}",
                code, firstName, lastName, email, salary, departmentId, userField);
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.test";
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
