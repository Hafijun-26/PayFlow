package com.payflow.dashboard;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.department.Department;
import com.payflow.department.DepartmentRepository;
import com.payflow.employee.Employee;
import com.payflow.employee.EmployeeRepository;
import com.payflow.employee.EmploymentStatus;
import com.payflow.payroll.PayrollRepository;
import com.payflow.payroll.PayrollService;
import com.payflow.payroll.PayrollStatus;
import com.payflow.payroll.dto.PayrollStatusRequest;
import com.payflow.payroll.dto.PayrollGenerationRequest;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardIntegrationTest {
    private static final String PASSWORD = "DashboardTestPassword2026";
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private UserRepository users;
    @Autowired private RoleRepository roles;
    @Autowired private DepartmentRepository departments;
    @Autowired private EmployeeRepository employees;
    @Autowired private PayrollRepository payrolls;
    @Autowired private PayrollService payrollService;
    @Autowired private PasswordEncoder encoder;

    @Test
    void adminDashboardAggregatesSavedPayrollsAndIncludesSixCalendarMonths() throws Exception {
        String admin = account(RoleName.ADMIN);
        Department department = departments.saveAndFlush(new Department("D-" + suffix(), "Engineering " + suffix(), null));
        Employee active = employee(department, "ACTIVE", EmploymentStatus.ACTIVE);
        Employee inactive = employee(department, "INACTIVE", EmploymentStatus.INACTIVE);
        YearMonth selected = YearMonth.now();

        payrollService.generate(request(active, selected, "100.00", "50.00")); // net 1050.00
        var paid = payrollService.generate(request(inactive, selected, "0.00", "200.00")); // net 1800.00
        payrollService.updateStatus(paid.id(), new PayrollStatusRequest(PayrollStatus.PAID));
        BigDecimal[] expected = new BigDecimal[6];
        for (int i = 0; i < 6; i++) expected[i] = new BigDecimal("0.00");
        expected[5] = new BigDecimal("1850.00");
        for (int i = 0; i < 5; i++) {
            payrollService.generate(request(active, selected.minusMonths(5 - i), "0.00", "0.00"));
            expected[i] = new BigDecimal("1000.00");
        }

        mockMvc.perform(get("/api/dashboard/admin").param("year", String.valueOf(selected.getYear()))
                        .param("month", String.valueOf(selected.getMonthValue())).header("Authorization", bearer(login(admin))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalEmployees").value(2))
                .andExpect(jsonPath("$.activeEmployees").value(1)).andExpect(jsonPath("$.inactiveEmployees").value(1))
                .andExpect(jsonPath("$.totalDepartments").value(1)).andExpect(jsonPath("$.payrollExpenditure").value(1850.0))
                .andExpect(jsonPath("$.generatedPayrollRecords").value(1)).andExpect(jsonPath("$.paidPayrollRecords").value(1))
                .andExpect(jsonPath("$.recentPayrollActivity.length()").value(7))
                .andExpect(jsonPath("$.monthlyExpenditure.length()").value(6))
                .andExpect(jsonPath("$.monthlyExpenditure[0].expenditure").value(1000.0))
                .andExpect(jsonPath("$.monthlyExpenditure[5].expenditure").value(1850.0));

        var data = payrolls.summarizeMonths(key(selected.minusMonths(5)), key(selected));
        assertThat(data).hasSize(6);
        assertThat(payrolls.findAll()).hasSize(7);
        for (int i = 0; i < 6; i++) {
            assertThat(expected[i]).isEqualByComparingTo(data.get(i).getExpenditure());
            assertThat(data.get(i).getYear()).isEqualTo(selected.minusMonths(5 - i).getYear());
            assertThat(data.get(i).getMonth()).isEqualTo(selected.minusMonths(5 - i).getMonthValue());
        }
    }

    @Test
    void hrCanViewManagerDashboardButEmployeeCannot() throws Exception {
        YearMonth period = YearMonth.now();
        String hrToken = login(account(RoleName.HR));
        String employeeToken = login(account(RoleName.EMPLOYEE));
        mockMvc.perform(get("/api/dashboard/admin").param("year", String.valueOf(period.getYear()))
                        .param("month", String.valueOf(period.getMonthValue())).header("Authorization", bearer(hrToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalEmployees").value(0))
                .andExpect(jsonPath("$.payrollExpenditure").value(0.0));
        mockMvc.perform(get("/api/dashboard/admin").param("year", String.valueOf(period.getYear()))
                        .param("month", String.valueOf(period.getMonthValue())).header("Authorization", bearer(employeeToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/dashboard/admin").param("year", "2101").param("month", "13")
                        .header("Authorization", bearer(hrToken)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void employeeDashboardIsLimitedToLinkedUsersOwnProfileAndPayroll() throws Exception {
        String ownEmail = account(RoleName.EMPLOYEE);
        String otherEmail = account(RoleName.EMPLOYEE);
        Department department = departments.saveAndFlush(new Department("D-" + suffix(), "Support " + suffix(), null));
        Employee own = employee(department, "OWN", EmploymentStatus.ACTIVE);
        own.setUser(users.findByEmailIgnoreCase(ownEmail).orElseThrow());
        employees.saveAndFlush(own);
        Employee other = employee(department, "OTHER", EmploymentStatus.ACTIVE);
        other.setUser(users.findByEmailIgnoreCase(otherEmail).orElseThrow());
        employees.saveAndFlush(other);
        YearMonth period = YearMonth.now();
        payrollService.generate(request(own, period, "0.00", "0.00"));
        payrollService.generate(request(other, period, "500.00", "0.00"));
        String token = login(ownEmail);

        MvcResult result = mockMvc.perform(get("/api/dashboard/employee").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.employeeProfile.employeeCode").value(own.getEmployeeCode()))
                .andExpect(jsonPath("$.latestNetSalary").value(1000.0)).andExpect(jsonPath("$.recentPayrollHistory.length()").value(1))
                .andReturn();
        JsonNode response = mapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.toString()).doesNotContain("OTHER").doesNotContain("1500");
        mockMvc.perform(get("/api/dashboard/employee").header("Authorization", bearer(login(account(RoleName.HR)))))
                .andExpect(status().isForbidden());
    }

    private Employee employee(Department department, String prefix, EmploymentStatus status) {
        Employee employee = new Employee(prefix + "-" + suffix(), prefix, "Person", prefix.toLowerCase() + suffix() + "@example.test",
                LocalDate.of(2024, 1, 1), new BigDecimal("1000.00"), department);
        employee.setStatus(status);
        return employees.saveAndFlush(employee);
    }

    private PayrollGenerationRequest request(Employee employee, YearMonth month, String allowance, String deduction) {
        return new PayrollGenerationRequest(employee.getId(), month.getYear(), month.getMonthValue(),
                List.of(new com.payflow.payroll.dto.SalaryComponentRequest("Allowance", new BigDecimal(allowance))),
                List.of(new com.payflow.payroll.dto.SalaryComponentRequest("Deduction", new BigDecimal(deduction))));
    }

    private String account(RoleName roleName) {
        String email = suffix() + "@example.test";
        Role role = roles.findByName(roleName).orElseThrow();
        User user = new User(email, encoder.encode(PASSWORD), "Dashboard Tester");
        user.addRole(role);
        users.saveAndFlush(user);
        return email;
    }

    private String login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(java.util.Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String suffix() { return UUID.randomUUID().toString().substring(0, 12); }
    private String bearer(String token) { return "Bearer " + token; }
    private int key(YearMonth month) { return month.getYear() * 100 + month.getMonthValue(); }
}
