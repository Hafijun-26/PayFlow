package com.payflow.auth;

import com.payflow.user.Role;
import com.payflow.user.RoleName;
import com.payflow.user.RoleRepository;
import com.payflow.user.User;
import com.payflow.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AdminAccountProvisionerTest {
    private final UserRepository users = mock(UserRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

    @Test
    void provisionsAdminOnlyWhenExplicitlyEnabled() {
        when(users.findByEmailIgnoreCase("admin@payflow.com")).thenReturn(java.util.Optional.empty());
        when(roles.findByName(RoleName.ADMIN)).thenReturn(java.util.Optional.of(new Role(RoleName.ADMIN)));
        when(users.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        new AdminAccountProvisioner(true, " Owner ", "SuppliedSecret!2026", users, roles, encoder).run(null);
        var captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getEmail()).isEqualTo("admin@payflow.com");
        assertThat(saved.getFullName()).isEqualTo("Owner");
        assertThat(saved.getRoles()).extracting(Role::getName).containsExactly(RoleName.ADMIN);
        assertThat(encoder.matches("SuppliedSecret!2026", saved.getPasswordHash())).isTrue();
    }

    @Test
    void updatesPasswordForExistingAdminWithoutChangingOtherFields() {
        Role adminRole = new Role(RoleName.ADMIN);
        User existing = new User("admin@payflow.com", encoder.encode("PreviousSecret!2026"), "Existing Admin");
        existing.addRole(adminRole);
        when(users.findByEmailIgnoreCase("admin@payflow.com")).thenReturn(java.util.Optional.of(existing));
        when(roles.findByName(RoleName.ADMIN)).thenReturn(java.util.Optional.of(adminRole));
        when(users.saveAndFlush(existing)).thenReturn(existing);

        new AdminAccountProvisioner(true, "Replacement Name", "ReplacementSecret!2026", users, roles, encoder).run(null);

        assertThat(existing.getEmail()).isEqualTo("admin@payflow.com");
        assertThat(existing.getFullName()).isEqualTo("Existing Admin");
        assertThat(existing.getRoles()).extracting(Role::getName).containsExactly(RoleName.ADMIN);
        assertThat(encoder.matches("ReplacementSecret!2026", existing.getPasswordHash())).isTrue();
        verify(users).saveAndFlush(existing);
    }

    @Test
    void disabledProvisioningDoesNothing() {
        new AdminAccountProvisioner(false, "", "", users, roles, encoder).run(null);
        verifyNoInteractions(users, roles);
    }

    @Test
    void refusesAdminEmailCollisionWithEmployeeOrHrAccount() {
        User employee = new User("admin@payflow.com", "unchanged-hash", "Existing Employee");
        employee.addRole(new Role(RoleName.EMPLOYEE));
        when(users.findByEmailIgnoreCase("admin@payflow.com")).thenReturn(java.util.Optional.of(employee));
        var provisioner = new AdminAccountProvisioner(true, "Owner", "ReplacementSecret!2026", users, roles, encoder);
        assertThatThrownBy(() -> provisioner.run(null)).isInstanceOf(IllegalStateException.class);
        verify(users, never()).saveAndFlush(any());
        assertThat(employee.getPasswordHash()).isEqualTo("unchanged-hash");
        assertThat(employee.getRoles()).extracting(Role::getName).containsExactly(RoleName.EMPLOYEE);
    }

    @Test
    void requiresAtLeastTwelveCharacters() {
        var provisioner = new AdminAccountProvisioner(true, "Owner", "TooShort123", users, roles, encoder);
        assertThatThrownBy(() -> provisioner.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 12 characters");
        verifyNoInteractions(users, roles);
    }
}
