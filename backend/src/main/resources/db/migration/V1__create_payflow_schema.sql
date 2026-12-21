-- PayFlow schema derived from the JPA entity mappings.
-- Roles are created by RoleInitializer; this migration intentionally creates no accounts or role data.

CREATE TABLE app_users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    enabled BIT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_app_users PRIMARY KEY (id),
    CONSTRAINT uk_app_users_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE app_roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(20) NOT NULL,
    CONSTRAINT pk_app_roles PRIMARY KEY (id),
    CONSTRAINT uk_app_roles_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    CONSTRAINT uk_user_roles_user_role PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES app_users (id),
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES app_roles (id)
) ENGINE=InnoDB;

-- InnoDB supplies the role_id index required by the foreign key.

CREATE TABLE departments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(20) NOT NULL,
    name VARCHAR(100) NOT NULL,
    normalized_name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    active BIT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT uk_departments_code UNIQUE (code),
    CONSTRAINT uk_departments_normalized_name UNIQUE (normalized_name)
) ENGINE=InnoDB;

CREATE TABLE employees (
    id BIGINT NOT NULL AUTO_INCREMENT,
    employee_code VARCHAR(30) NOT NULL,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80) NOT NULL,
    email VARCHAR(254) NOT NULL,
    phone VARCHAR(24),
    hire_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    base_salary DECIMAL(12,2) NOT NULL,
    department_id BIGINT NOT NULL,
    user_id BIGINT,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_employees PRIMARY KEY (id),
    CONSTRAINT uk_employees_code UNIQUE (employee_code),
    CONSTRAINT uk_employees_email UNIQUE (email),
    CONSTRAINT uk_employees_user_id UNIQUE (user_id),
    CONSTRAINT fk_employees_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_employees_user FOREIGN KEY (user_id) REFERENCES app_users (id)
) ENGINE=InnoDB;

CREATE INDEX ix_employees_status ON employees (status);

CREATE TABLE payroll_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    employee_id BIGINT NOT NULL,
    employee_code_snapshot VARCHAR(30) NOT NULL,
    employee_name_snapshot VARCHAR(161) NOT NULL,
    employee_email_snapshot VARCHAR(254) NOT NULL,
    department_name_snapshot VARCHAR(100) NOT NULL,
    payroll_year INT NOT NULL,
    payroll_month INT NOT NULL,
    basic_salary DECIMAL(12,2) NOT NULL,
    total_allowances DECIMAL(12,2) NOT NULL,
    total_deductions DECIMAL(12,2) NOT NULL,
    gross_salary DECIMAL(12,2) NOT NULL,
    net_salary DECIMAL(12,2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    generated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_payroll_records PRIMARY KEY (id),
    CONSTRAINT uk_payroll_employee_period UNIQUE (employee_id, payroll_year, payroll_month),
    CONSTRAINT fk_payroll_records_employee FOREIGN KEY (employee_id) REFERENCES employees (id)
) ENGINE=InnoDB;

CREATE INDEX ix_payroll_records_period ON payroll_records (payroll_year, payroll_month);
CREATE INDEX ix_payroll_records_generated_at ON payroll_records (generated_at);

CREATE TABLE payroll_components (
    id BIGINT NOT NULL AUTO_INCREMENT,
    payroll_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL,
    name VARCHAR(80) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    CONSTRAINT pk_payroll_components PRIMARY KEY (id),
    CONSTRAINT fk_payroll_components_payroll FOREIGN KEY (payroll_id) REFERENCES payroll_records (id)
) ENGINE=InnoDB;

-- InnoDB supplies the payroll_id index required by the foreign key.
