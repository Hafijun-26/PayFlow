package com.payflow.payroll;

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
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "payroll_components")
public class PayrollComponent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payroll_id", nullable = false)
    private Payroll payroll;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayrollComponentType type;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    protected PayrollComponent() {
    }

    PayrollComponent(PayrollComponentType type, String name, BigDecimal amount) {
        this.type = type;
        this.name = name;
        this.amount = amount;
    }

    void setPayroll(Payroll payroll) {
        this.payroll = payroll;
    }

    public Long getId() { return id; }
    public Payroll getPayroll() { return payroll; }
    public PayrollComponentType getType() { return type; }
    public String getName() { return name; }
    public BigDecimal getAmount() { return amount; }
}
