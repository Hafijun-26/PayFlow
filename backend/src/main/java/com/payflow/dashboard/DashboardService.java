package com.payflow.dashboard;

import com.payflow.dashboard.dto.AdminDashboardResponse;
import com.payflow.dashboard.dto.EmployeeDashboardResponse;
import com.payflow.dashboard.dto.EmployeeProfileSummary;
import com.payflow.dashboard.dto.MonthlyPayrollAggregate;
import com.payflow.dashboard.dto.MonthlyPayrollSummary;
import com.payflow.dashboard.dto.PayrollPeriodAggregate;
import com.payflow.dashboard.dto.PayrollSummary;
import com.payflow.dashboard.dto.RecentPayrollActivity;
import com.payflow.department.DepartmentRepository;
import com.payflow.employee.Employee;
import com.payflow.employee.EmployeeRepository;
import com.payflow.employee.EmploymentStatus;
import com.payflow.payroll.Payroll;
import com.payflow.payroll.PayrollRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final PayrollRepository payrollRepository;

    public DashboardService(EmployeeRepository employeeRepository, DepartmentRepository departmentRepository,
                            PayrollRepository payrollRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.payrollRepository = payrollRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse adminDashboard(int year, int month) {
        YearMonth selected = YearMonth.of(year, month);
        PayrollPeriodAggregate period = payrollRepository.summarizePeriod(year, month);
        Map<YearMonth, BigDecimal> totals = new HashMap<>();
        YearMonth first = selected.minusMonths(5);
        for (MonthlyPayrollAggregate aggregate : payrollRepository.summarizeMonths(
                periodKey(first), periodKey(selected))) {
            totals.put(YearMonth.of(aggregate.getYear(), aggregate.getMonth()),
                    aggregate.getExpenditure() == null ? ZERO : aggregate.getExpenditure());
        }
        List<MonthlyPayrollSummary> monthly = new ArrayList<>(6);
        for (int i = 0; i < 6; i++) {
            YearMonth item = first.plusMonths(i);
            monthly.add(new MonthlyPayrollSummary(item.getYear(), item.getMonthValue(), totals.getOrDefault(item, ZERO)));
        }
        List<RecentPayrollActivity> recent = payrollRepository.findTop10ByOrderByGeneratedAtDesc().stream()
                .map(this::toActivity).toList();
        long totalEmployees = employeeRepository.count();
        long activeEmployees = employeeRepository.countByStatus(EmploymentStatus.ACTIVE);
        return new AdminDashboardResponse(year, month, totalEmployees, activeEmployees,
                totalEmployees - activeEmployees, departmentRepository.count(),
                period.getExpenditure() == null ? ZERO : period.getExpenditure(),
                zeroIfNull(period.getGeneratedCount()), zeroIfNull(period.getPaidCount()), monthly, recent);
    }

    @Transactional(readOnly = true)
    public EmployeeDashboardResponse employeeDashboard(String email) {
        Employee employee = employeeRepository.findByUserEmailIgnoreCase(email).orElse(null);
        List<Payroll> history = payrollRepository.findAllByEmployeeUserEmailIgnoreCase(email,
                PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "generatedAt"))).getContent();
        PayrollSummary latest = history.isEmpty() ? null : PayrollSummary.from(history.get(0));
        return new EmployeeDashboardResponse(employee == null ? null : EmployeeProfileSummary.from(employee), latest,
                latest == null ? ZERO : latest.netSalary(), history.stream().map(PayrollSummary::from).toList());
    }

    private int periodKey(YearMonth month) {
        return month.getYear() * 100 + month.getMonthValue();
    }

    private long zeroIfNull(Long value) { return value == null ? 0 : value; }

    private RecentPayrollActivity toActivity(Payroll payroll) {
        return new RecentPayrollActivity(payroll.getId(), payroll.getEmployeeCode(), payroll.getEmployeeName(),
                payroll.getDepartmentName(), payroll.getYear(), payroll.getMonth(), payroll.getNetSalary(),
                payroll.getStatus(), payroll.getGeneratedAt());
    }
}
