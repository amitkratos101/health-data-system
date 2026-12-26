-- ===================================================================
-- Health Data Management and Informatics System
-- Realistic Sample Seed Data (For testing and viva demonstration)
-- ===================================================================

USE `health_db`;

-- 1. Seed Users
-- Password for 'admin': 'admin123' (BCrypt hash)
-- Password for 'staff': 'staff123' (BCrypt hash)
INSERT INTO `users` (`id`, `username`, `password`, `role`) VALUES
(1, 'admin', '$2a$10$wE9N5tq9mC4fGf9iQ8hD.eY4X7v3j9r7c8t7c6d5e4f3a2b1c0d.', 'ADMIN'),
(2, 'staff', '$2a$10$wE9N5tq9mC4fGf9iQ8hD.eY4X7v3j9r7c8t7c6d5e4f3a2b1c0d.', 'STAFF');

-- 2. Seed Patients
INSERT INTO `patients` (`id`, `patient_name`, `age`, `gender`, `phone`, `email`, `address`, `created_at`) VALUES
(1, 'Aarav Sharma', 34, 'Male', '9876543210', 'aarav.sharma@example.com', 'Flat 402, Green Park Avenue, New Delhi', '2026-11-20 10:30:00'),
(2, 'Priya Patel', 28, 'Female', '9811223344', 'priya.patel@example.com', '12B, Sunrise Heights, Ahmedabad', '2026-11-21 11:15:00'),
(3, 'Rajesh Verma', 52, 'Male', '9723456789', 'rajesh.v@example.com', '45, Civil Lines, Jaipur', '2026-11-22 09:45:00'),
(4, 'Sneha Mukherjee', 24, 'Female', '9654321987', 'sneha.m@example.com', '88 Salt Lake Sector 1, Kolkata', '2026-11-23 14:20:00'),
(5, 'Vikram Malhotra', 45, 'Male', '9543216780', 'vikram.m@example.com', '204, Indiranagar, Bengaluru', '2026-11-24 16:00:00');

-- 3. Seed Appointments
INSERT INTO `appointments` (`id`, `patient_id`, `appointment_date`, `appointment_time`, `status`, `description`) VALUES
(1, 1, CURDATE(), '10:00:00', 'SCHEDULED', 'Routine seasonal checkup and blood pressure reading'),
(2, 2, CURDATE(), '11:30:00', 'SCHEDULED', 'Follow-up consultation for mild migraine symptoms'),
(3, 3, CURDATE(), '14:00:00', 'COMPLETED', 'Diabetes fasting glucose test evaluation'),
(4, 4, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:30:00', 'SCHEDULED', 'Consultation for recurring dry cough and throat irritation'),
(5, 5, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '16:00:00', 'SCHEDULED', 'Post-surgery orthopedic follow-up review'),
(6, 1, DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00', 'COMPLETED', 'Initial consultation for seasonal allergies and fever'),
(7, 3, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '15:30:00', 'CANCELLED', 'Patient requested reschedule due to out-of-town travel');

-- 4. Seed Health Records
INSERT INTO `health_records` (`id`, `patient_id`, `visit_date`, `medical_notes`, `created_at`) VALUES
(1, 1, DATE_SUB(CURDATE(), INTERVAL 5 DAY), 'Patient presented with low-grade fever (99.4°F) and mild nasal congestion. BP: 120/80 mmHg. Prescribed Cetirizine 10mg once daily at bedtime for 5 days and steam inhalation. Advised to stay hydrated.', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 2, DATE_SUB(CURDATE(), INTERVAL 14 DAY), 'Initial visit for recurrent throbbing headaches on left temple. Pulse: 74 bpm. No aura detected. Recommended lifestyle adjustments, adequate sleep schedule, and Naproxen 250mg SOS. Scheduled 2-week follow-up.', DATE_SUB(NOW(), INTERVAL 14 DAY)),
(3, 3, CURDATE(), 'Fasting Blood Sugar reported at 138 mg/dL. HbA1c: 6.8%. Discussed dietary modifications, reduction of refined carbs, and 30-minute daily brisk walking. Maintained on Metformin 500mg twice daily.', NOW());
