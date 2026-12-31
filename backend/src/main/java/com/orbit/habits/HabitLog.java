package com.orbit.habits;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "habit_logs")
public class HabitLog extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "habit_id", nullable = false)
    private UUID habitId;

    @Column(name = "log_date", nullable = false)
    private LocalDate logDate;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "COMPLETED"; // COMPLETED, SKIPPED, REST, MISSED

    @Column(name = "logged_value", nullable = false)
    private double value = 0.0;

    @Column(name = "notes", length = 400)
    private String notes;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getHabitId() { return habitId; }
    public void setHabitId(UUID habitId) { this.habitId = habitId; }
    public LocalDate getLogDate() { return logDate; }
    public void setLogDate(LocalDate logDate) { this.logDate = logDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
