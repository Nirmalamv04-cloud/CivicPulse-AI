package com.civicpulse.user.service;

import com.civicpulse.common.exception.BadRequestException;
import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.common.exception.DuplicateResourceException;
import com.civicpulse.common.exception.InvalidCredentialsException;
import com.civicpulse.common.exception.ResourceNotFoundException;
import com.civicpulse.common.response.PageResponse;
import com.civicpulse.common.util.PageRequests;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.user.dto.ChangePasswordRequest;
import com.civicpulse.user.dto.CreateUserRequest;
import com.civicpulse.user.dto.RegisterRequest;
import com.civicpulse.user.dto.UpdateProfileRequest;
import com.civicpulse.user.dto.UpdateRoleRequest;
import com.civicpulse.user.dto.UserResponse;
import com.civicpulse.user.entity.Role;
import com.civicpulse.user.entity.User;
import com.civicpulse.user.mapper.UserMapper;
import com.civicpulse.user.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private static final Map<String, String> SORTS = Map.of(
            "createdAt", "createdAt", "fullName", "fullName", "email", "email", "role", "role");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUser;
    private final DepartmentDirectory departmentDirectory;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       CurrentUserProvider currentUser, DepartmentDirectory departmentDirectory) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
        this.departmentDirectory = departmentDirectory;
    }

    // ---------- self-service ----------

    /** Public citizen registration. Always creates a CITIZEN - privileged roles can never be self-assigned. */
    @Transactional
    public User registerCitizen(RegisterRequest request) {
        return createEntity(request.email(), request.password(), request.fullName(), request.phone(),
                Role.CITIZEN, null);
    }

    @Transactional(readOnly = true)
    public UserResponse getMe() {
        return UserMapper.toResponse(getEntity(currentUser.require().getId()));
    }

    @Transactional
    public UserResponse updateMe(UpdateProfileRequest request) {
        User user = getEntity(currentUser.require().getId());
        user.setFullName(request.fullName().trim());
        user.setPhone(blankToNull(request.phone()));
        return UserMapper.toResponse(user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = getEntity(currentUser.require().getId());
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    // ---------- admin ----------

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        Long departmentId = validateRoleAndDepartment(request.role(), request.departmentId());
        User user = createEntity(request.email(), request.password(), request.fullName(), request.phone(),
                request.role(), departmentId);
        log.info("Account {} created with role {}", user.getEmail(), user.getRole());
        return UserMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(Role role, String keyword, Boolean enabled,
                                             Integer page, Integer size, String sortBy, String direction) {
        Pageable pageable = PageRequests.of(page, size, sortBy, direction, SORTS, "createdAt");
        String like = (keyword == null || keyword.isBlank()) ? null
                : "%" + keyword.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\")
                        .replace("%", "\\%").replace("_", "\\_") + "%";

        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (enabled != null) {
                predicates.add(cb.equal(root.get("enabled"), enabled));
            }
            if (like != null) {
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), like, '\\'),
                        cb.like(cb.lower(root.get("email")), like, '\\')));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<User> result = userRepository.findAll(spec, pageable);
        return PageResponse.of(result, UserMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return UserMapper.toResponse(getEntity(id));
    }

    @Transactional
    public UserResponse changeRole(Long id, UpdateRoleRequest request) {
        AuthenticatedUser actor = currentUser.require();
        if (actor.getId().equals(id)) {
            throw new BusinessRuleException("You cannot change your own role");
        }
        User user = getEntity(id);
        Long departmentId = validateRoleAndDepartment(request.role(), request.departmentId());
        user.setRole(request.role());
        user.setDepartmentId(departmentId);
        log.info("Role of {} changed to {} by {}", user.getEmail(), request.role(), actor.getEmail());
        return UserMapper.toResponse(user);
    }

    @Transactional
    public UserResponse setEnabled(Long id, boolean enabled) {
        AuthenticatedUser actor = currentUser.require();
        if (actor.getId().equals(id) && !enabled) {
            throw new BusinessRuleException("You cannot disable your own account");
        }
        User user = getEntity(id);
        user.setEnabled(enabled);
        return UserMapper.toResponse(user);
    }

    // ---------- used by other modules ----------

    /** Makes the user an officer of the department (called by the department module, admin-only). */
    @Transactional
    public UserResponse assignToDepartment(Long userId, Long departmentId) {
        User user = getEntity(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new BusinessRuleException("Administrator accounts cannot be assigned to a department");
        }
        if (!user.isEnabled()) {
            throw new BusinessRuleException("Disabled accounts cannot be assigned to a department");
        }
        user.setRole(Role.DEPARTMENT_OFFICER);
        user.setDepartmentId(departmentId);
        return UserMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findOfficers(Long departmentId) {
        return userRepository.findByDepartmentIdAndRoleOrderByFullNameAsc(departmentId, Role.DEPARTMENT_OFFICER)
                .stream().map(UserMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public User getEntity(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    @Transactional(readOnly = true)
    public User getReference(Long id) {
        return userRepository.getReferenceById(id);
    }

    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email.trim());
    }

    @Transactional(readOnly = true)
    public boolean adminExists() {
        return userRepository.existsByRole(Role.ADMIN);
    }

    @Transactional
    public User createBootstrapAdmin(String email, String password, String fullName) {
        return createEntity(email, password, fullName, null, Role.ADMIN, null);
    }

    // ---------- helpers ----------

    private User createEntity(String email, String rawPassword, String fullName, String phone,
                              Role role, Long departmentId) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setFullName(fullName.trim());
        user.setPhone(blankToNull(phone));
        user.setRole(role);
        user.setDepartmentId(departmentId);
        user.setEnabled(true);
        return userRepository.save(user);
    }

    private Long validateRoleAndDepartment(Role role, Long departmentId) {
        if (role == Role.DEPARTMENT_OFFICER) {
            if (departmentId == null) {
                throw new BadRequestException("departmentId is required for DEPARTMENT_OFFICER");
            }
            if (!departmentDirectory.isActiveDepartment(departmentId)) {
                throw new BusinessRuleException("Department " + departmentId + " does not exist or is inactive");
            }
            return departmentId;
        }
        if (departmentId != null) {
            throw new BadRequestException("departmentId is only valid for DEPARTMENT_OFFICER");
        }
        return null;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
