package com.orbit.habits;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "habits")
public class Habit extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "life_area_id")
    private UUID lifeAreaId;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "description", length = 400)
    private String description;

    @Column(name = "habit_type", nullable = false, length = 24)
    private String habitType = "YES_NO"; // YES_NO, NUMERICAL, DURATION, WEEKLY_TARGET

    @Column(name = "frequency", nullable = false, length = 16)
    private String frequency = "DAILY"; // DAILY, WEEKLY, CUSTOM

    @Column(name = "target_value", nullable = false)
    private double targetValue = 1.0;

    @Column(name = "target_unit", length = 32)
    private String targetUnit;

    @Column(name = "weekly_target", nullable = false)
    private int weeklyTarget = 7;

    @Column(name = "scheduled_days", length = 64)
    private String scheduledDays; // e.g. "MON,TUE,WED,THU,FRI,SAT,SUN"

    @Column(name = "rest_days", length = 64)
    private String restDays; // e.g. "SUN"

    @Column(name = "reminder_time")
    private LocalTime reminderTime;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "archived", nullable = false)
    private boolean archived = false;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getLifeAreaId() { return lifeAreaId; }
    public void setLifeAreaId(UUID lifeAreaId) { this.lifeAreaId = lifeAreaId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getHabitType() { return habitType; }
    public void setHabitType(String habitType) { this.habitType = habitType; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
    public double getTargetValue() { return targetValue; }
    public void setTargetValue(double targetValue) { this.targetValue = targetValue; }
    public String getTargetUnit() { return targetUnit; }
    public void setTargetUnit(String targetUnit) { this.targetUnit = targetUnit; }
    public int getWeeklyTarget() { return weeklyTarget; }
    public void setWeeklyTarget(int weeklyTarget) { this.weeklyTarget = weeklyTarget; }
    public String getScheduledDays() { return scheduledDays; }
    public void setScheduledDays(String scheduledDays) { this.scheduledDays = scheduledDays; }
    public String getRestDays() { return restDays; }
    public void setRestDays(String restDays) { this.restDays = restDays; }
    public LocalTime getReminderTime() { return reminderTime; }
    public void setReminderTime(LocalTime reminderTime) { this.reminderTime = reminderTime; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}

