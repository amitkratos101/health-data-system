package com.healthcare.security;

import java.util.Locale;
import java.util.Set;

/**
 * Application roles. ADMIN and STAFF manage clinic data; PATIENT accesses only their own data.
 */
public enum UserRole {
    ADMIN,
    STAFF,
    PATIENT;

    public static final Set<UserRole> CLINICAL_STAFF = Set.of(ADMIN, STAFF);

    public static boolean isClinicalStaff(String role) {
        if (role == null) {
            return false;
        }
        try {
            return CLINICAL_STAFF.contains(UserRole.valueOf(role.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public static UserRole parse(String role) {
        if (role == null) {
            return null;
        }
        try {
            return UserRole.valueOf(role.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
