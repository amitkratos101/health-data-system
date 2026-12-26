package com.healthcare.repository;

import com.healthcare.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findAllByOrderByAppointmentDateAscAppointmentTimeAsc();

    List<Appointment> findByAppointmentDateOrderByAppointmentTimeAsc(LocalDate appointmentDate);

    List<Appointment> findByPatientIdOrderByAppointmentDateDesc(Long patientId);

    long countByAppointmentDate(LocalDate appointmentDate);

    long countByStatusIgnoreCase(String status);

    List<Appointment> findTop5ByOrderByAppointmentDateDescAppointmentTimeDesc();

    /**
     * Check for scheduling conflict: another non-cancelled appointment at the exact same date and time.
     */
    @Query("SELECT COUNT(a) > 0 FROM Appointment a WHERE " +
           "a.appointmentDate = :date AND " +
           "a.appointmentTime = :time AND " +
           "UPPER(a.status) != 'CANCELLED' AND " +
           "(:excludeId IS NULL OR a.id != :excludeId)")
    boolean existsConflictingAppointment(@Param("date") LocalDate date,
                                        @Param("time") LocalTime time,
                                        @Param("excludeId") Long excludeId);
}
