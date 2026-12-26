package com.healthcare.dto;

import java.util.List;
import java.util.Map;

public class DashboardStatsDto {

    private long totalPatients;
    private long totalAppointments;
    private long todayAppointments;
    private long totalHealthRecords;

    private long scheduledCount;
    private long completedCount;
    private long cancelledCount;

    private List<PatientDto> recentPatients;
    private List<AppointmentDto> todayAppointmentList;

    public DashboardStatsDto() {
    }

    public DashboardStatsDto(long totalPatients, long totalAppointments, long todayAppointments,
                             long totalHealthRecords, long scheduledCount, long completedCount,
                             long cancelledCount, List<PatientDto> recentPatients,
                             List<AppointmentDto> todayAppointmentList) {
        this.totalPatients = totalPatients;
        this.totalAppointments = totalAppointments;
        this.todayAppointments = todayAppointments;
        this.totalHealthRecords = totalHealthRecords;
        this.scheduledCount = scheduledCount;
        this.completedCount = completedCount;
        this.cancelledCount = cancelledCount;
        this.recentPatients = recentPatients;
        this.todayAppointmentList = todayAppointmentList;
    }

    public long getTotalPatients() {
        return totalPatients;
    }

    public void setTotalPatients(long totalPatients) {
        this.totalPatients = totalPatients;
    }

    public long getTotalAppointments() {
        return totalAppointments;
    }

    public void setTotalAppointments(long totalAppointments) {
        this.totalAppointments = totalAppointments;
    }

    public long getTodayAppointments() {
        return todayAppointments;
    }

    public void setTodayAppointments(long todayAppointments) {
        this.todayAppointments = todayAppointments;
    }

    public long getTotalHealthRecords() {
        return totalHealthRecords;
    }

    public void setTotalHealthRecords(long totalHealthRecords) {
        this.totalHealthRecords = totalHealthRecords;
    }

    public long getScheduledCount() {
        return scheduledCount;
    }

    public void setScheduledCount(long scheduledCount) {
        this.scheduledCount = scheduledCount;
    }

    public long getCompletedCount() {
        return completedCount;
    }

    public void setCompletedCount(long completedCount) {
        this.completedCount = completedCount;
    }

    public long getCancelledCount() {
        return cancelledCount;
    }

    public void setCancelledCount(long cancelledCount) {
        this.cancelledCount = cancelledCount;
    }

    public List<PatientDto> getRecentPatients() {
        return recentPatients;
    }

    public void setRecentPatients(List<PatientDto> recentPatients) {
        this.recentPatients = recentPatients;
    }

    public List<AppointmentDto> getTodayAppointmentList() {
        return todayAppointmentList;
    }

    public void setTodayAppointmentList(List<AppointmentDto> todayAppointmentList) {
        this.todayAppointmentList = todayAppointmentList;
    }
}
