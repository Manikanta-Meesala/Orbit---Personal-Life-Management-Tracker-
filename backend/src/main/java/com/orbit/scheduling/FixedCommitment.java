package com.orbit.scheduling;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "fixed_commitments")
public class FixedCommitment extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "life_area_id") private UUID lifeAreaId;
    @Column(name = "title", nullable = false, length = 160) private String title;
    @Column(name = "category", nullable = false, length = 40) private String category = "FIXED";
    @Column(name = "days_of_week", nullable = false, length = 64) private String daysOfWeek = "MON,TUE,WED,THU,FRI,SAT,SUN";
    @Column(name = "start_time", nullable = false) private LocalTime startTime;
    @Column(name = "end_time", nullable = false) private LocalTime endTime;
    @Column(name = "active", nullable = false) private boolean active = true;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getLifeAreaId() { return lifeAreaId; }
    public void setLifeAreaId(UUID lifeAreaId) { this.lifeAreaId = lifeAreaId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDaysOfWeek() { return daysOfWeek; }
    public void setDaysOfWeek(String daysOfWeek) { this.daysOfWeek = daysOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}

