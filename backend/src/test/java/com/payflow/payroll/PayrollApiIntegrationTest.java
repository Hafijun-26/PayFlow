package com.payflow.payroll;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.department.DepartmentService;
import com.payflow.employee.EmployeeService;
import com.payflow.payroll.dto.PayrollGenerationRequest;
import com.payflow.payroll.dto.SalaryComponentRequest;
import com.payflow.user.Role;
import com.payflow.user.RoleName;
import com.payflow.user.RoleRepository;
import com.payflow.user.User;
import com.payflow.user.UserRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PayrollApiIntegrationTest {
    private static final String PASSWORD = "PayFlowTestPassword2026";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private DepartmentService departmentService;
    @Autowired private EmployeeService employeeService;
    @Autowired private PayrollRepository payrollRepository;
    @Autowired private PayrollService payrollService;

    @Test
    void adminAndHrCanGenerateUniquePayrollAndTrackPaidStatus() throws Exception {
        String adminToken = login(createAccount(RoleName.ADMIN, "payroll-admin"));
        String hrToken = login(createAccount(RoleName.HR, "payroll-hr"));
        Long departmentId = createDepartment(hrToken, "Payroll Engineering");
        Long employeeId = createEmployee(hrToken, departmentId, "Payroll Person", "payroll-person@example.test",
                null, "1000.00");
        String generation = payrollJson(employeeId, 2026, 4,
                List.of(new SalaryComponentRequest("Housing allowance", new BigDecimal("100.005"))),
                List.of(new SalaryComponentRequest("Tax", new BigDecimal("50.00"))));

        MvcResult created = mockMvc.perform(post("/api/payroll/generate").header("Authorization", bearer(hrToken))
                        .contentType(MediaType.APPLICATION_JSON).content(generation))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeId").value(employeeId))
                .andExpect(jsonPath("$.basicSalary").value(1000.00))
                .andExpect(jsonPath("$.totalAllowances").value(100.01))
                .andExpect(jsonPath("$.grossSalary").value(1100.01))
                .andExpect(jsonPath("$.totalDeductions").value(50.00))
                .andExpect(jsonPath("$.netSalary").value(1050.01))
                .andExpect(jsonPath("$.status").value("GENERATED"))
                .andExpect(jsonPath("$.allowances[0].name").value("Housing allowance"))
                .andReturn();
        Long payrollId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/payroll/generate").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(generation))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Payroll already exists for this employee and period"));
        mockMvc.perform(get("/api/payroll/{id}", payrollId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.netSalary").value(1050.01));
        mockMvc.perform(patch("/api/payroll/{id}/status", payrollId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PAID\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
        mockMvc.perform(get("/api/payroll").param("employeeId", employeeId.toString()).param("year", "2026")
                        .param("month", "4").header("Authorization", bearer(hrToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].status").value("PAID"));
    }

    @Test
    void employeeCanOnlySeeOwnHistoryDetailsAndDownloadOwnPdf() throws Exception {
        String hrToken = login(createAccount(RoleName.HR, "isolation-hr"));
        String ownEmail = createAccount(RoleName.EMPLOYEE, "own-payroll");
        String otherEmail = createAccount(RoleName.EMPLOYEE, "other-payroll");
        Long departmentId = createDepartment(hrToken, "Payroll Support");
        Long ownEmployeeId = createEmployee(hrToken, departmentId, "Own Employee", ownEmail,
                findUserId(ownEmail), "2500.00");
        Long otherEmployeeId = createEmployee(hrToken, departmentId, "Other Employee", otherEmail,
                findUserId(otherEmail), "3200.00");
        Long ownPayrollId = generatePayroll(hrToken, ownEmployeeId, 2026, 5, List.of(), List.of());
        Long otherPayrollId = generatePayroll(hrToken, otherEmployeeId, 2026, 5, List.of(), List.of());
        String employeeToken = login(ownEmail);

        mockMvc.perform(get("/api/payroll/my").header("Authorization", bearer(employeeToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(ownPayrollId));
        mockMvc.perform(get("/api/payroll/my/{id}", ownPayrollId).header("Authorization", bearer(employeeToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.employeeId").value(ownEmployeeId));
        mockMvc.perform(get("/api/payroll/my/{id}", otherPayrollId).header("Authorization", bearer(employeeToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/payroll/{id}", ownPayrollId).header("Authorization", bearer(employeeToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/payslips/{id}/pdf", ownPayrollId).header("Authorization", bearer(employeeToken)))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("attachment; filename=")))
                .andExpect(result -> {
                    try (PDDocument pdf = Loader.loadPDF(result.getResponse().getContentAsByteArray())) {
                        String text = new PDFTextStripper().getText(pdf);
                        assertThat(text).contains("PAYFLOW", "EMPLOYEE PAYSLIP", "Own Employee", "Basic salary",
                                "Gross salary", "NET SALARY", "2500.00", "2026");
                    }
                });
        mockMvc.perform(get("/api/payslips/{id}/pdf", otherPayrollId).header("Authorization", bearer(employeeToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsNegativeAmountsAndDeductionsAboveGrossWithoutPersistingPayroll() throws Exception {
        String hrToken = login(createAccount(RoleName.HR, "negative-hr"));
        Long departmentId = createDepartment(hrToken, "Payroll QA");
        Long employeeId = createEmployee(hrToken, departmentId, "Negative Test", "negative@example.test", null, "1000.00");

        mockMvc.perform(post("/api/payroll/generate").header("Authorization", bearer(hrToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payrollJson(employeeId, 2026, 6,
                                List.of(new SalaryComponentRequest("Invalid", new BigDecimal("-1.00"))), List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['allowances[0].amount']").exists());
        mockMvc.perform(post("/api/payroll/generate").header("Authorization", bearer(hrToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payrollJson(employeeId, 2026, 6, List.of(),
                                List.of(new SalaryComponentRequest("Excess tax", new BigDecimal("1000.01"))))))
                .andExpect(status().isUnprocessableEntity());
        assertThat(payrollRepository.existsByEmployeeIdAndYearAndMonth(employeeId, 2026, 6)).isFalse();
    }

    @Test
    void payrollGenerationTransactionRollsBackIfAComponentCannotBeStored() throws Exception {
        String hrToken = login(createAccount(RoleName.HR, "transaction-hr"));
        Long departmentId = createDepartment(hrToken, "Payroll Transaction");
        Long employeeId = createEmployee(hrToken, departmentId, "Rollback Employee", "rollback@example.test", null, "1800.00");
        PayrollGenerationRequest invalidStoredComponent = new PayrollGenerationRequest(employeeId, 2026, 7,
                List.of(new SalaryComponentRequest("A".repeat(81), new BigDecimal("10.00"))), List.of());

        assertThatThrownBy(() -> payrollService.generate(invalidStoredComponent))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(payrollRepository.existsByEmployeeIdAndYearAndMonth(employeeId, 2026, 7)).isFalse();
    }

    @Test
    void employeeRoleCannotGenerateOrChangePayrollStatus() throws Exception {
        String hrToken = login(createAccount(RoleName.HR, "permissions-hr"));
        Long departmentId = createDepartment(hrToken, "Payroll Permissions");
        String employeeEmail = createAccount(RoleName.EMPLOYEE, "payroll-employee");
        Long employeeId = createEmployee(hrToken, departmentId, "Payroll Employee", employeeEmail,
                findUserId(employeeEmail), "2100.00");
        Long payrollId = generatePayroll(hrToken, employeeId, 2026, 8, List.of(), List.of());
        String employeeToken = login(employeeEmail);

        mockMvc.perform(post("/api/payroll/generate").header("Authorization", bearer(employeeToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payrollJson(employeeId, 2026, 9, List.of(), List.of())))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/payroll/{id}/status", payrollId).header("Authorization", bearer(employeeToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PAID\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void payrollHistorySupportsFiltersPaginationAndSorting() throws Exception {
        String adminToken = login(createAccount(RoleName.ADMIN, "history-admin"));
        Long departmentId = createDepartment(adminToken, "Payroll History");
        Long firstEmployeeId = createEmployee(adminToken, departmentId, "History One", "history-one@example.test", null, "1000.00");
        Long secondEmployeeId = createEmployee(adminToken, departmentId, "History Two", "history-two@example.test", null, "2000.00");
        generatePayroll(adminToken, firstEmployeeId, 2026, 9, List.of(), List.of());
        generatePayroll(adminToken, firstEmployeeId, 2026, 10, List.of(), List.of());
        generatePayroll(adminToken, secondEmployeeId, 2026, 10, List.of(), List.of());

        mockMvc.perform(get("/api/payroll").param("year", "2026").param("month", "10")
                        .param("page", "0").param("size", "1").param("sort", "grossSalary,desc")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].employeeId").value(secondEmployeeId))
                .andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.totalPages").value(2));
    }

    private String createAccount(RoleName roleName, String prefix) {
        String email = uniqueEmail(prefix);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = new User(email, passwordEncoder.encode(PASSWORD), prefix);
        user.addRole(role);
        userRepository.saveAndFlush(user);
        return email;
    }

    private String login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private Long createDepartment(String token, String name) throws Exception {
        String code = "P-" + UUID.randomUUID().toString().substring(0, 8);
        MvcResult result = mockMvc.perform(post("/api/departments").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new com.payflow.department.dto.DepartmentRequest(code, name, null, true))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long createEmployee(String token, Long departmentId, String name, String email, Long userId,
                                String baseSalary) throws Exception {
        com.payflow.employee.dto.EmployeeRequest request = new com.payflow.employee.dto.EmployeeRequest(
                "P-" + UUID.randomUUID().toString().substring(0, 10), name.split(" ")[0], name.substring(name.indexOf(' ') + 1),
                email, null, LocalDate.of(2024, 1, 1), com.payflow.employee.EmploymentStatus.ACTIVE,
                new BigDecimal(baseSalary), departmentId, userId);
        MvcResult result = mockMvc.perform(post("/api/employees").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long generatePayroll(String token, Long employeeId, int year, int month,
                                 List<SalaryComponentRequest> allowances, List<SalaryComponentRequest> deductions) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/payroll/generate").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payrollJson(employeeId, year, month, allowances, deductions)))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private String payrollJson(Long employeeId, int year, int month, List<SalaryComponentRequest> allowances,
                               List<SalaryComponentRequest> deductions) throws Exception {
        return objectMapper.writeValueAsString(new PayrollGenerationRequest(employeeId, year, month, allowances, deductions));
    }

    private Long findUserId(String email) {
        return userRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.test";
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
