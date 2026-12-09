package com.civicpulse.security;

import com.civicpulse.user.entity.Role;
import com.civicpulse.user.entity.User;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** The principal stored in the SecurityContext. Built from the database on every request. */
public class AuthenticatedUser implements UserDetails {

    private final Long id;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final Long departmentId;
    private final boolean enabled;

    public AuthenticatedUser(Long id, String email, String passwordHash, Role role, Long departmentId,
                             boolean enabled) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.departmentId = departmentId;
        this.enabled = enabled;
    }

    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(user.getId(), user.getEmail(), user.getPasswordHash(), user.getRole(),
                user.getDepartmentId(), user.isEnabled());
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public Long getDepartmentId() { return departmentId; }
    public boolean isAdmin() { return role == Role.ADMIN; }
    public boolean isOfficer() { return role == Role.DEPARTMENT_OFFICER; }
    public boolean isCitizen() { return role == Role.CITIZEN; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isEnabled() { return enabled; }
}
