package com.orbit.fitness;

import com.orbit.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "body_measurements")
public class BodyMeasurement extends BaseEntity {
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "measured_date", nullable = false) private LocalDate measuredDate;
    @Column(name = "weight_kg") private Double weightKg;
    @Column(name = "height_cm") private Double heightCm;
    @Column(name = "chest_cm") private Double chestCm;
    @Column(name = "waist_cm") private Double waistCm;
    @Column(name = "shoulders_cm") private Double shouldersCm;
    @Column(name = "arms_cm") private Double armsCm;
    @Column(name = "notes", length = 400) private String notes;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public LocalDate getMeasuredDate() { return measuredDate; }
    public void setMeasuredDate(LocalDate measuredDate) { this.measuredDate = measuredDate; }
    public Double getWeightKg() { return weightKg; }
    public void setWeightKg(Double weightKg) { this.weightKg = weightKg; }
    public Double getHeightCm() { return heightCm; }
    public void setHeightCm(Double heightCm) { this.heightCm = heightCm; }
    public Double getChestCm() { return chestCm; }
    public void setChestCm(Double chestCm) { this.chestCm = chestCm; }
    public Double getWaistCm() { return waistCm; }
    public void setWaistCm(Double waistCm) { this.waistCm = waistCm; }
    public Double getShouldersCm() { return shouldersCm; }
    public void setShouldersCm(Double shouldersCm) { this.shouldersCm = shouldersCm; }
    public Double getArmsCm() { return armsCm; }
    public void setArmsCm(Double armsCm) { this.armsCm = armsCm; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

