package com.healthcare.config;

import com.healthcare.entity.Appointment;
import com.healthcare.entity.HealthRecord;
import com.healthcare.entity.Patient;
import com.healthcare.entity.User;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.HealthRecordRepository;
import com.healthcare.repository.PatientRepository;
import com.healthcare.repository.UserRepository;
import com.healthcare.security.UserRole;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Automatically seeds the database with initial users and realistic test records
 * on first startup if tables are empty.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final HealthRecordRepository healthRecordRepository;
    private final PasswordUtil passwordUtil;

    public DataInitializer(UserRepository userRepository,
                           PatientRepository patientRepository,
                           AppointmentRepository appointmentRepository,
                           HealthRecordRepository healthRecordRepository,
                           PasswordUtil passwordUtil) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.healthRecordRepository = healthRecordRepository;
        this.passwordUtil = passwordUtil;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        seedPatientsAndRecords();
        seedDemoPatientAccount();
    }

    private void seedDemoPatientAccount() {
        boolean hasPatientAccount = userRepository.findAll().stream()
                .anyMatch(u -> UserRole.PATIENT.name().equalsIgnoreCase(u.getRole()));
        if (hasPatientAccount) {
            return;
        }
        Patient firstPatient = patientRepository.findAll().stream().findFirst().orElse(null);
        if (firstPatient == null || userRepository.existsByUsername("patient1")) {
            return;
        }
        userRepository.save(new User("patient1", passwordUtil.hashPassword("patient123"),
                UserRole.PATIENT.name(), firstPatient));
        System.out.println(">>> DataInitializer: Seeded demo patient account (patient1 / patient123) linked to "
                + firstPatient.getPatientName());
    }

    private void seedUsers() {
        if (userRepository.count() == 0) {
            // Seed Admin User (admin / admin123)
            User admin = new User(
                    "admin",
                    passwordUtil.hashPassword("admin123"),
                    "ADMIN"
            );
            userRepository.save(admin);

            // Seed Staff User (staff / staff123)
            User staff = new User(
                    "staff",
                    passwordUtil.hashPassword("staff123"),
                    "STAFF"
            );
            userRepository.save(staff);

            System.out.println(">>> DataInitializer: Seeded default users (admin/admin123, staff/staff123)");
        }
    }

    private void seedPatientsAndRecords() {
        if (patientRepository.count() == 0) {
            Patient p1 = new Patient("Aarav Sharma", 34, "Male", "9876543210", "aarav.sharma@example.com", "Flat 402, Green Park Avenue, New Delhi");
            Patient p2 = new Patient("Priya Patel", 28, "Female", "9811223344", "priya.patel@example.com", "12B, Sunrise Heights, Ahmedabad");
            Patient p3 = new Patient("Rajesh Verma", 52, "Male", "9723456789", "rajesh.v@example.com", "45, Civil Lines, Jaipur");
            Patient p4 = new Patient("Sneha Mukherjee", 24, "Female", "9654321987", "sneha.m@example.com", "88 Salt Lake Sector 1, Kolkata");
            Patient p5 = new Patient("Vikram Malhotra", 45, "Male", "9543216780", "vikram.m@example.com", "204, Indiranagar, Bengaluru");

            p1 = patientRepository.save(p1);
            p2 = patientRepository.save(p2);
            p3 = patientRepository.save(p3);
            p4 = patientRepository.save(p4);
            p5 = patientRepository.save(p5);

            LocalDate today = LocalDate.now();

            // Seed Appointments
            Appointment a1 = new Appointment(p1, today, LocalTime.of(10, 0), "SCHEDULED", "Routine seasonal checkup and blood pressure reading");
            Appointment a2 = new Appointment(p2, today, LocalTime.of(11, 30), "SCHEDULED", "Follow-up consultation for mild migraine symptoms");
            Appointment a3 = new Appointment(p3, today, LocalTime.of(14, 0), "COMPLETED", "Diabetes fasting glucose test evaluation");
            Appointment a4 = new Appointment(p4, today.plusDays(1), LocalTime.of(9, 30), "SCHEDULED", "Consultation for recurring dry cough and throat irritation");
            Appointment a5 = new Appointment(p5, today.plusDays(2), LocalTime.of(16, 0), "SCHEDULED", "Post-surgery orthopedic follow-up review");
            Appointment a6 = new Appointment(p1, today.minusDays(5), LocalTime.of(10, 0), "COMPLETED", "Initial consultation for seasonal allergies and fever");
            Appointment a7 = new Appointment(p3, today.minusDays(2), LocalTime.of(15, 30), "CANCELLED", "Patient requested reschedule due to out-of-town travel");

            appointmentRepository.save(a1);
            appointmentRepository.save(a2);
            appointmentRepository.save(a3);
            appointmentRepository.save(a4);
            appointmentRepository.save(a5);
            appointmentRepository.save(a6);
            appointmentRepository.save(a7);

            // Seed Health Records
            HealthRecord r1 = new HealthRecord(p1, today.minusDays(5),
                    "Patient presented with low-grade fever (99.4°F) and mild nasal congestion. BP: 120/80 mmHg. Prescribed Cetirizine 10mg once daily at bedtime for 5 days and steam inhalation. Advised to stay hydrated.");
            HealthRecord r2 = new HealthRecord(p2, today.minusDays(14),
                    "Initial visit for recurrent throbbing headaches on left temple. Pulse: 74 bpm. No aura detected. Recommended lifestyle adjustments, adequate sleep schedule, and Naproxen 250mg SOS. Scheduled 2-week follow-up.");
            HealthRecord r3 = new HealthRecord(p3, today,
                    "Fasting Blood Sugar reported at 138 mg/dL. HbA1c: 6.8%. Discussed dietary modifications, reduction of refined carbs, and 30-minute daily brisk walking. Maintained on Metformin 500mg twice daily.");

            healthRecordRepository.save(r1);
            healthRecordRepository.save(r2);
            healthRecordRepository.save(r3);

            System.out.println(">>> DataInitializer: Seeded sample patients, appointments, and health records.");
        }
    }
}
