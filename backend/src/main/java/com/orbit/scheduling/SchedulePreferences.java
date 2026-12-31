package com.orbit.scheduling;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "schedule_preferences")
public class SchedulePreferences extends BaseEntity {
    @Column(name = "user_id", nullable = false, unique = true) private UUID userId;
    @Column(name = "wake_time", nullable = false) private LocalTime wakeTime = LocalTime.of(6, 0);
    @Column(name = "bed_time", nullable = false) private LocalTime bedTime = LocalTime.of(23, 0);
    @Column(name = "max_session_minutes", nullable = false) private int maxSessionMinutes = 60;
    @Column(name = "break_minutes", nullable = false) private int breakMinutes = 10;
    @Column(name = "default_strategy", nullable = false, length = 24) private String defaultStrategy = "BALANCED";
    @Column(name = "weekly_holidays", nullable = false, length = 64) private String weeklyHolidays = "";
    @Column(name = "study_window_start") private LocalTime studyWindowStart;
    @Column(name = "study_window_end") private LocalTime studyWindowEnd;
    @Column(name = "workout_window_start") private LocalTime workoutWindowStart;
    @Column(name = "workout_window_end") private LocalTime workoutWindowEnd;
    @Column(name = "weight_priority", nullable = false) private double weightPriority = 0.25;
    @Column(name = "weight_deadline", nullable = false) private double weightDeadline = 0.20;
    @Column(name = "weight_missed", nullable = false) private double weightMissed = 0.15;
    @Column(name = "weight_revision", nullable = false) private double weightRevision = 0.15;
    @Column(name = "weight_balance", nullable = false) private double weightBalance = 0.25;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public LocalTime getWakeTime() { return wakeTime; }
    public void setWakeTime(LocalTime wakeTime) { this.wakeTime = wakeTime; }
    public LocalTime getBedTime() { return bedTime; }
    public void setBedTime(LocalTime bedTime) { this.bedTime = bedTime; }
    public int getMaxSessionMinutes() { return maxSessionMinutes; }
    public void setMaxSessionMinutes(int maxSessionMinutes) { this.maxSessionMinutes = maxSessionMinutes; }
    public int getBreakMinutes() { return breakMinutes; }
    public void setBreakMinutes(int breakMinutes) { this.breakMinutes = breakMinutes; }
    public String getDefaultStrategy() { return defaultStrategy; }
    public void setDefaultStrategy(String defaultStrategy) { this.defaultStrategy = defaultStrategy; }
    public String getWeeklyHolidays() { return weeklyHolidays; }
    public void setWeeklyHolidays(String weeklyHolidays) { this.weeklyHolidays = weeklyHolidays; }
    public LocalTime getStudyWindowStart() { return studyWindowStart; }
    public void setStudyWindowStart(LocalTime studyWindowStart) { this.studyWindowStart = studyWindowStart; }
    public LocalTime getStudyWindowEnd() { return studyWindowEnd; }
    public void setStudyWindowEnd(LocalTime studyWindowEnd) { this.studyWindowEnd = studyWindowEnd; }
    public LocalTime getWorkoutWindowStart() { return workoutWindowStart; }
    public void setWorkoutWindowStart(LocalTime workoutWindowStart) { this.workoutWindowStart = workoutWindowStart; }
    public LocalTime getWorkoutWindowEnd() { return workoutWindowEnd; }
    public void setWorkoutWindowEnd(LocalTime workoutWindowEnd) { this.workoutWindowEnd = workoutWindowEnd; }
    public double getWeightPriority() { return weightPriority; }
    public void setWeightPriority(double weightPriority) { this.weightPriority = weightPriority; }
    public double getWeightDeadline() { return weightDeadline; }
    public void setWeightDeadline(double weightDeadline) { this.weightDeadline = weightDeadline; }
    public double getWeightMissed() { return weightMissed; }
    public void setWeightMissed(double weightMissed) { this.weightMissed = weightMissed; }
    public double getWeightRevision() { return weightRevision; }
    public void setWeightRevision(double weightRevision) { this.weightRevision = weightRevision; }
    public double getWeightBalance() { return weightBalance; }
    public void setWeightBalance(double weightBalance) { this.weightBalance = weightBalance; }
}

