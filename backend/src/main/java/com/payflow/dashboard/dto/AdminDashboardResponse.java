package com.payflow.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminDashboardResponse(int year, int month, long totalEmployees, long activeEmployees,
                                     long inactiveEmployees, long totalDepartments, BigDecimal payrollExpenditure,
                                     long generatedPayrollRecords, long paidPayrollRecords,
                                     List<MonthlyPayrollSummary> monthlyExpenditure,
                                     List<RecentPayrollActivity> recentPayrollActivity) { }
