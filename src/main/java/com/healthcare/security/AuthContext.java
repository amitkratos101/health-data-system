package com.healthcare.security;

import com.healthcare.entity.User;
import com.healthcare.exception.BadRequestException;
import com.healthcare.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Resolves the authenticated {@link User} from Spring Security's context and
 * enforces role / patient-ownership boundaries across all backend APIs.
 */
@Component
public class AuthContext {

    private final UserRepository userRepository;

    public AuthContext(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Authentication authentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    public User currentUser() {
        Authentication auth = authentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            throw new AccessDeniedException("Authentication required");
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Authenticated account not found"));
    }

    public String currentUsername() {
        return currentUser().getUsername();
    }

    public boolean isPatient() {
        return UserRole.PATIENT.name().equalsIgnoreCase(currentUser().getRole());
    }

    public boolean isClinicalStaff() {
        return UserRole.isClinicalStaff(currentUser().getRole());
    }

    public void requireClinicalStaff() {
        if (!isClinicalStaff()) {
            throw new AccessDeniedException("Access denied. Admin or Staff role is required.");
        }
    }

    /**
     * Returns the patient ID linked to the logged-in PATIENT account.
     */
    public Long currentPatientId() {
        User user = currentUser();
        if (!UserRole.PATIENT.name().equalsIgnoreCase(user.getRole())) {
            throw new AccessDeniedException("This endpoint is available only to patient accounts.");
        }
        if (user.getPatient() == null) {
            throw new BadRequestException("Your patient account is not linked to a patient record. Please contact clinic staff.");
        }
        return user.getPatient().getId();
    }

    /**
     * Allows ADMIN/STAFF full access; restricts PATIENT strictly to their own patient ID.
     */
    public void assertPatientAccess(Long patientId) {
        if (patientId == null) {
            throw new BadRequestException("Patient ID is required");
        }
        if (isClinicalStaff()) {
            return;
        }
        if (!patientId.equals(currentPatientId())) {
            throw new AccessDeniedException("You are not authorized to access another patient's data.");
        }
    }
}
