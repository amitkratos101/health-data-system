package com.healthcare.service;

import com.healthcare.config.PasswordUtil;
import com.healthcare.dto.AuthResponse;
import com.healthcare.dto.LoginRequest;
import com.healthcare.dto.PatientRegistrationRequest;
import com.healthcare.dto.RegisterRequest;
import com.healthcare.entity.Patient;
import com.healthcare.entity.User;
import com.healthcare.exception.BadRequestException;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.repository.PatientRepository;
import com.healthcare.repository.UserRepository;
import com.healthcare.security.UserRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final PasswordUtil passwordUtil;

    public AuthService(UserRepository userRepository,
                       PatientRepository patientRepository,
                       PasswordUtil passwordUtil) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.passwordUtil = passwordUtil;
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid username or password"));

        if (!passwordUtil.matches(request.getPassword(), user.getPassword())) {
            throw new BadRequestException("Invalid username or password");
        }

        return toAuthResponse(user, "Login successful");
    }

    /**
     * Registers ADMIN or STAFF accounts only. Patient accounts must self-register
     * via {@link #registerPatient(PatientRegistrationRequest)} or be created by staff
     * through the patient registration flow.
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("Username '" + request.getUsername() + "' is already taken");
        }

        String normalizedRole = request.getRole() != null ? request.getRole().toUpperCase().trim() : "STAFF";
        UserRole role = UserRole.parse(normalizedRole);
        if (role == null || !UserRole.isClinicalStaff(normalizedRole)) {
            throw new BadRequestException("Staff registration only allows ADMIN or STAFF roles");
        }

        String hashedPassword = passwordUtil.hashPassword(request.getPassword());
        User newUser = new User(request.getUsername().trim(), hashedPassword, role.name());
        User savedUser = userRepository.save(newUser);

        return toAuthResponse(savedUser, "User registered successfully");
    }

    /**
     * Public patient self-registration. Reuses an existing unlinked Patient record
     * with the same phone number to avoid duplicate patient accounts, and links the
     * new PATIENT user to that patient via users.patient_id.
     */
    @Transactional
    public AuthResponse registerPatient(PatientRegistrationRequest request) {
        String username = request.getUsername().trim();
        if (userRepository.existsByUsername(username)) {
            throw new BadRequestException("Username '" + username + "' is already taken");
        }

        String phone = request.getPhone().trim();
        Patient patient = patientRepository.findByPhone(phone).stream().findFirst().orElse(null);

        if (patient != null) {
            boolean alreadyLinked = userRepository.findByPatientId(patient.getId()).isPresent();
            if (alreadyLinked) {
                throw new BadRequestException(
                        "A patient account already exists for this phone number. Please sign in or contact clinic staff.");
            }
            if (request.getEmail() != null && !request.getEmail().isBlank() && patient.getEmail() == null) {
                patient.setEmail(request.getEmail().trim());
            }
            if (request.getAddress() != null && !request.getAddress().isBlank() && patient.getAddress() == null) {
                patient.setAddress(request.getAddress().trim());
            }
            patient = patientRepository.save(patient);
        } else {
            Patient newPatient = new Patient();
            newPatient.setPatientName(request.getPatientName().trim());
            newPatient.setAge(request.getAge());
            newPatient.setGender(request.getGender().trim());
            newPatient.setPhone(phone);
            newPatient.setEmail(request.getEmail() != null ? request.getEmail().trim() : null);
            newPatient.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
            patient = patientRepository.save(newPatient);
        }

        String hashedPassword = passwordUtil.hashPassword(request.getPassword());
        User user = new User(username, hashedPassword, UserRole.PATIENT.name(), patient);
        User saved = userRepository.save(user);

        return toAuthResponse(saved, "Patient account registered successfully");
    }

    public AuthResponse toAuthResponse(User user, String message) {
        Long patientId = (user.getPatient() != null) ? user.getPatient().getId() : null;
        return new AuthResponse(user.getId(), user.getUsername(), user.getRole(), patientId, message);
    }
}
