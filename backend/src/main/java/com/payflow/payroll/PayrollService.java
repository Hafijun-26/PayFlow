package com.payflow.payroll;

import com.payflow.common.exception.ResourceConflictException;
import com.payflow.common.exception.ResourceNotFoundException;
import com.payflow.common.pagination.PageSupport;
import com.payflow.employee.Employee;
import com.payflow.employee.EmployeeRepository;
import com.payflow.payroll.dto.PayrollComponentResponse;
import com.payflow.payroll.dto.PayrollGenerationRequest;
import com.payflow.payroll.dto.PayrollResponse;
import com.payflow.payroll.dto.PayrollStatusRequest;
import com.payflow.payroll.dto.SalaryComponentRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class PayrollService {
    private static final Set<String> SORT_FIELDS = Set.of("id", "year", "month", "generatedAt", "status",
            "basicSalary", "grossSalary", "netSalary", "employee.employeeCode");

    private final PayrollRepository payrollRepository;
    private final EmployeeRepository employeeRepository;
    private final PayrollCalculator calculator;

    public PayrollService(PayrollRepository payrollRepository, EmployeeRepository employeeRepository,
                         PayrollCalculator calculator) {
        this.payrollRepository = payrollRepository;
        this.employeeRepository = employeeRepository;
        this.calculator = calculator;
    }

    @Transactional
    public PayrollResponse generate(PayrollGenerationRequest request) {
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee " + request.employeeId() + " was not found"));
        if (payrollRepository.existsByEmployeeIdAndYearAndMonth(employee.getId(), request.year(), request.month())) {
            throw new ResourceConflictException("Payroll already exists for this employee and period");
        }

        PayrollTotals totals = calculator.calculate(employee.getBaseSalary(), request.allowances(), request.deductions());
        Payroll payroll = new Payroll(employee, request.year(), request.month(), totals.basicSalary(),
                totals.totalAllowances(), totals.totalDeductions(), totals.grossSalary(), totals.netSalary());
        request.allowances().forEach(component -> payroll.addComponent(new PayrollComponent(
                PayrollComponentType.ALLOWANCE, component.name().trim(), calculator.money(component.amount(), "Allowance amount"))));
        request.deductions().forEach(component -> payroll.addComponent(new PayrollComponent(
                PayrollComponentType.DEDUCTION, component.name().trim(), calculator.money(component.amount(), "Deduction amount"))));
        return toResponse(payrollRepository.saveAndFlush(payroll));
    }

    @Transactional(readOnly = true)
    public Page<PayrollResponse> history(Long employeeId, Integer year, Integer month, Pageable pageable) {
        Pageable safePageable = PageSupport.limitAndValidateSort(pageable, SORT_FIELDS);
        return payrollRepository.findAll(PayrollSpecifications.filter(employeeId, year, month), safePageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<PayrollResponse> ownHistory(String email, Pageable pageable) {
        Pageable safePageable = PageSupport.limitAndValidateSort(pageable, SORT_FIELDS);
        return payrollRepository.findAllByEmployeeUserEmailIgnoreCase(email, safePageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PayrollResponse getById(Long id) {
        return toResponse(getPayroll(id));
    }

    @Transactional(readOnly = true)
    public PayrollResponse getOwnById(Long id, String email) {
        Payroll payroll = payrollRepository.findByIdAndEmployeeUserEmailIgnoreCase(id, email)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll " + id + " was not found"));
        return toResponse(payroll);
    }

    @Transactional
    public PayrollResponse updateStatus(Long id, PayrollStatusRequest request) {
        Payroll payroll = getPayroll(id);
        payroll.setStatus(request.status());
        return toResponse(payrollRepository.save(payroll));
    }

    @Transactional(readOnly = true)
    public Payroll getPayrollForPayslip(Long id, String email, boolean manager) {
        if (manager) return getPayroll(id);
        return payrollRepository.findByIdAndEmployeeUserEmailIgnoreCase(id, email)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll " + id + " was not found"));
    }

    private Payroll getPayroll(Long id) {
        return payrollRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll " + id + " was not found"));
    }

    private PayrollResponse toResponse(Payroll payroll) {
        List<PayrollComponentResponse> allowances = payroll.getComponents().stream()
                .filter(component -> component.getType() == PayrollComponentType.ALLOWANCE)
                .map(this::toComponentResponse).toList();
        List<PayrollComponentResponse> deductions = payroll.getComponents().stream()
                .filter(component -> component.getType() == PayrollComponentType.DEDUCTION)
                .map(this::toComponentResponse).toList();
        return new PayrollResponse(payroll.getId(), payroll.getEmployee().getId(), payroll.getEmployeeCode(),
                payroll.getEmployeeName(), payroll.getEmployeeEmail(), payroll.getDepartmentName(),
                payroll.getYear(), payroll.getMonth(), payroll.getBasicSalary(), allowances,
                payroll.getTotalAllowances(), deductions, payroll.getTotalDeductions(), payroll.getGrossSalary(),
                payroll.getNetSalary(), payroll.getStatus(), payroll.getGeneratedAt());
    }

    private PayrollComponentResponse toComponentResponse(PayrollComponent component) {
        return new PayrollComponentResponse(component.getName(), component.getType(), component.getAmount());
    }
}
