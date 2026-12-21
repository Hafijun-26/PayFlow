package com.payflow.payroll;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.List;
import org.springframework.data.repository.query.Param;
import com.payflow.dashboard.dto.MonthlyPayrollAggregate;
import com.payflow.dashboard.dto.PayrollPeriodAggregate;

public interface PayrollRepository extends JpaRepository<Payroll, Long>, JpaSpecificationExecutor<Payroll> {
    boolean existsByEmployeeIdAndYearAndMonth(Long employeeId, int year, int month);
    Page<Payroll> findAllByEmployeeUserEmailIgnoreCase(String email, Pageable pageable);
    Optional<Payroll> findByIdAndEmployeeUserEmailIgnoreCase(Long id, String email);

    @org.springframework.data.jpa.repository.Query("select count(p) as recordCount, coalesce(sum(p.netSalary), 0) as expenditure, " +
            "sum(case when p.status = com.payflow.payroll.PayrollStatus.GENERATED then 1 else 0 end) as generatedCount, " +
            "sum(case when p.status = com.payflow.payroll.PayrollStatus.PAID then 1 else 0 end) as paidCount " +
            "from Payroll p where p.year = :year and p.month = :month")
    PayrollPeriodAggregate summarizePeriod(@Param("year") int year, @Param("month") int month);

    @org.springframework.data.jpa.repository.Query("select p.year as year, p.month as month, sum(p.netSalary) as expenditure " +
            "from Payroll p where (p.year * 100 + p.month) between :fromPeriod and :toPeriod " +
            "group by p.year, p.month")
    List<MonthlyPayrollAggregate> summarizeMonths(@Param("fromPeriod") int fromPeriod,
                                                  @Param("toPeriod") int toPeriod);

    List<Payroll> findTop10ByOrderByGeneratedAtDesc();
}
