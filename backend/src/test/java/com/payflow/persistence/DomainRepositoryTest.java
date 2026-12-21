package com.payflow.persistence;

import com.payflow.department.Department;
import com.payflow.department.DepartmentRepository;
import com.payflow.employee.Employee;
import com.payflow.employee.EmployeeRepository;
import com.payflow.user.Role;
import com.payflow.user.RoleName;
import com.payflow.user.RoleRepository;
import com.payflow.user.User;
import com.payflow.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class DomainRepositoryTest {
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EntityManager entityManager;

    @Test
    void persistsUserRolesAsEnumsAndNormalizesEmail() {
        Role role = roleRepository.saveAndFlush(new Role(RoleName.HR));
        User user = new User(" HR@Example.com ", "already-encoded-value", "HR Manager");
        user.addRole(role);
        userRepository.saveAndFlush(user);
        entityManager.clear();

        User loaded = userRepository.findByEmailIgnoreCase("hr@example.com").orElseThrow();

        assertThat(loaded.getEmail()).isEqualTo("hr@example.com");
        assertThat(loaded.getRoles()).extracting(Role::getName).containsExactly(RoleName.HR);
    }

    @Test
    void persistsEmployeeDepartmentRelationshipAndBigDecimalSalary() {
        Department department = departmentRepository.saveAndFlush(
                new Department("eng", "Engineering", "Product engineering"));
        Employee employee = new Employee(" e-100 ", "Ada", "Lovelace", "ADA@EXAMPLE.COM",
                LocalDate.of(2024, 1, 15), new BigDecimal("125000.50"), department);
        employeeRepository.saveAndFlush(employee);
        entityManager.clear();

        Employee loaded = employeeRepository.findByEmployeeCodeIgnoreCase("E-100").orElseThrow();

        assertThat(loaded.getEmployeeCode()).isEqualTo("E-100");
        assertThat(loaded.getEmail()).isEqualTo("ada@example.com");
        assertThat(loaded.getBaseSalary()).isEqualByComparingTo("125000.50");
        assertThat(loaded.getDepartment().getName()).isEqualTo("Engineering");
    }

    @Test
    void listsEmployeesInDepartmentInStableNameOrder() {
        Department department = departmentRepository.saveAndFlush(new Department("ops", "Operations", null));
        employeeRepository.save(new Employee("E-2", "Zoe", "Adams", "zoe@example.com",
                LocalDate.of(2023, 4, 1), new BigDecimal("50000.00"), department));
        employeeRepository.save(new Employee("E-1", "Amy", "Adams", "amy@example.com",
                LocalDate.of(2023, 4, 1), new BigDecimal("51000.00"), department));
        employeeRepository.flush();

        List<Employee> employees = employeeRepository.findAllByDepartmentIdOrderByLastNameAscFirstNameAsc(department.getId());

        assertThat(employees).extracting(Employee::getFirstName).containsExactly("Amy", "Zoe");
    }

    @Test
    void rejectsDuplicateDepartmentCodeAfterNormalization() {
        departmentRepository.saveAndFlush(new Department("finance", "Finance", null));

        assertThatThrownBy(() -> departmentRepository.saveAndFlush(new Department(" FINANCE ", "Accounting", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
