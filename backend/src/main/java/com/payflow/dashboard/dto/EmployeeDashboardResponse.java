package com.payflow.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;

public record EmployeeDashboardResponse(EmployeeProfileSummary employeeProfile, PayrollSummary latestPayroll,
                                       BigDecimal latestNetSalary, List<PayrollSummary> recentPayrollHistory) { }
