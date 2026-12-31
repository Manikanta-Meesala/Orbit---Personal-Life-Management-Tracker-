package com.orbit.user;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "user_preferences")
public class UserPreferences extends BaseEntity {

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "timezone", nullable = false, length = 64)
    private String timezone = "Asia/Kolkata";

    @Column(name = "date_format", nullable = false, length = 32)
    private String dateFormat = "DD MMM YYYY";

    @Column(name = "clock_format", nullable = false, length = 8)
    private String clockFormat = "12H";

    @Column(name = "theme_mode", nullable = false, length = 16)
    private String themeMode = "SYSTEM";

    @Column(name = "accent_color", nullable = false, length = 32)
    private String accentColor = "indigo";

    @Column(name = "default_study_minutes", nullable = false)
    private int defaultStudyMinutes = 50;

    @Column(name = "default_break_minutes", nullable = false)
    private int defaultBreakMinutes = 10;

    @Column(name = "daily_start_time", nullable = false)
    private LocalTime dailyStartTime = LocalTime.of(6, 0);

    @Column(name = "daily_end_time", nullable = false)
    private LocalTime dailyEndTime = LocalTime.of(23, 0);

    @Column(name = "weekly_rest_days", nullable = false, length = 64)
    private String weeklyRestDays = "SUNDAY";

    @Column(name = "notifications_enabled", nullable = false)
    private boolean notificationsEnabled = false;

    @Column(name = "ai_processing_consent", nullable = false)
    private boolean aiProcessingConsent = false;

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public String getDateFormat() {
        return dateFormat;
    }

    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }

    public String getClockFormat() {
        return clockFormat;
    }

    public void setClockFormat(String clockFormat) {
        this.clockFormat = clockFormat;
    }

    public String getThemeMode() {
        return themeMode;
    }

    public void setThemeMode(String themeMode) {
        this.themeMode = themeMode;
    }

    public String getAccentColor() {
        return accentColor;
    }

    public void setAccentColor(String accentColor) {
        this.accentColor = accentColor;
    }

    public int getDefaultStudyMinutes() {
        return defaultStudyMinutes;
    }

    public void setDefaultStudyMinutes(int defaultStudyMinutes) {
        this.defaultStudyMinutes = defaultStudyMinutes;
    }

    public int getDefaultBreakMinutes() {
        return defaultBreakMinutes;
    }

    public void setDefaultBreakMinutes(int defaultBreakMinutes) {
        this.defaultBreakMinutes = defaultBreakMinutes;
    }

    public LocalTime getDailyStartTime() {
        return dailyStartTime;
    }

    public void setDailyStartTime(LocalTime dailyStartTime) {
        this.dailyStartTime = dailyStartTime;
    }

    public LocalTime getDailyEndTime() {
        return dailyEndTime;
    }

    public void setDailyEndTime(LocalTime dailyEndTime) {
        this.dailyEndTime = dailyEndTime;
    }

    public String getWeeklyRestDays() {
        return weeklyRestDays;
    }

    public void setWeeklyRestDays(String weeklyRestDays) {
        this.weeklyRestDays = weeklyRestDays;
    }

    public boolean isNotificationsEnabled() {
        return notificationsEnabled;
    }

    public void setNotificationsEnabled(boolean notificationsEnabled) {
        this.notificationsEnabled = notificationsEnabled;
    }

    public boolean isAiProcessingConsent() {
        return aiProcessingConsent;
    }

    public void setAiProcessingConsent(boolean aiProcessingConsent) {
        this.aiProcessingConsent = aiProcessingConsent;
    }
}

