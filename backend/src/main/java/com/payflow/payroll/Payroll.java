package com.payflow.payroll;

import com.payflow.employee.Employee;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "payroll_records", uniqueConstraints = @UniqueConstraint(
        name = "uk_payroll_employee_period", columnNames = {"employee_id", "payroll_year", "payroll_month"}))
public class Payroll {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "employee_code_snapshot", nullable = false, length = 30)
    private String employeeCode;

    @Column(name = "employee_name_snapshot", nullable = false, length = 161)
    private String employeeName;

    @Column(name = "employee_email_snapshot", nullable = false, length = 254)
    private String employeeEmail;

    @Column(name = "department_name_snapshot", nullable = false, length = 100)
    private String departmentName;

    @Column(name = "payroll_year", nullable = false)
    private int year;

    @Column(name = "payroll_month", nullable = false)
    private int month;

    @Column(name = "basic_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal basicSalary;

    @Column(name = "total_allowances", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAllowances;

    @Column(name = "total_deductions", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalDeductions;

    @Column(name = "gross_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal grossSalary;

    @Column(name = "net_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal netSalary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayrollStatus status = PayrollStatus.GENERATED;

    @Column(name = "generated_at", nullable = false, updatable = false)
    private Instant generatedAt;

    @OneToMany(mappedBy = "payroll", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<PayrollComponent> components = new ArrayList<>();

    protected Payroll() {
    }

    public Payroll(Employee employee, int year, int month, BigDecimal basicSalary,
                   BigDecimal totalAllowances, BigDecimal totalDeductions,
                   BigDecimal grossSalary, BigDecimal netSalary) {
        this.employee = employee;
        this.employeeCode = employee.getEmployeeCode();
        this.employeeName = employee.getFirstName() + " " + employee.getLastName();
        this.employeeEmail = employee.getEmail();
        this.departmentName = employee.getDepartment().getName();
        this.year = year;
        this.month = month;
        this.basicSalary = basicSalary;
        this.totalAllowances = totalAllowances;
        this.totalDeductions = totalDeductions;
        this.grossSalary = grossSalary;
        this.netSalary = netSalary;
    }

    public void addComponent(PayrollComponent component) {
        component.setPayroll(this);
        components.add(component);
    }

    @PrePersist
    void beforeInsert() {
        generatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; }
    public String getEmployeeCode() { return employeeCode; }
    public String getEmployeeName() { return employeeName; }
    public String getEmployeeEmail() { return employeeEmail; }
    public String getDepartmentName() { return departmentName; }
    public int getYear() { return year; }
    public int getMonth() { return month; }
    public BigDecimal getBasicSalary() { return basicSalary; }
    public BigDecimal getTotalAllowances() { return totalAllowances; }
    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public BigDecimal getGrossSalary() { return grossSalary; }
    public BigDecimal getNetSalary() { return netSalary; }
    public PayrollStatus getStatus() { return status; }
    public void setStatus(PayrollStatus status) { this.status = status; }
    public Instant getGeneratedAt() { return generatedAt; }
    public List<PayrollComponent> getComponents() { return components; }
}
