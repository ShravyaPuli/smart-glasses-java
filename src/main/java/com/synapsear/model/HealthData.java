package com.synapsear.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/**
 * Health Data Model
 * 
 * Represents health monitoring data from sensors.
 * Equivalent to the sensor data structure in Python implementation.
 * 
 * @author Shravya Puli
 */
public class HealthData {
    
    @JsonProperty("heartRate")
    private int heartRate;
    
    @JsonProperty("spo2")
    private int spo2;
    
    @JsonProperty("temperature")
    private double temperature;
    
    @JsonProperty("systolicBP")
    private int systolicBP;
    
    @JsonProperty("diastolicBP")
    private int diastolicBP;
    
    @JsonProperty("timestamp")
    private LocalDateTime timestamp;
    
    @JsonProperty("isConnected")
    private boolean isConnected;
    
    @JsonProperty("fallDetected")
    private boolean fallDetected;
    
    @JsonProperty("gpsLatitude")
    private double gpsLatitude;
    
    @JsonProperty("gpsLongitude")
    private double gpsLongitude;

    // Default constructor
    public HealthData() {
        this.timestamp = LocalDateTime.now();
        this.isConnected = false;
        this.fallDetected = false;
    }

    // Constructor with essential parameters
    public HealthData(int heartRate, int spo2, double temperature) {
        this();
        this.heartRate = heartRate;
        this.spo2 = spo2;
        this.temperature = temperature;
        this.isConnected = true;
    }

    // Getters and Setters
    public int getHeartRate() {
        return heartRate;
    }

    public void setHeartRate(int heartRate) {
        this.heartRate = heartRate;
    }

    public int getSpo2() {
        return spo2;
    }

    public void setSpo2(int spo2) {
        this.spo2 = spo2;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }

    public int getSystolicBP() {
        return systolicBP;
    }

    public void setSystolicBP(int systolicBP) {
        this.systolicBP = systolicBP;
    }

    public int getDiastolicBP() {
        return diastolicBP;
    }

    public void setDiastolicBP(int diastolicBP) {
        this.diastolicBP = diastolicBP;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isConnected() {
        return isConnected;
    }

    public void setConnected(boolean connected) {
        isConnected = connected;
    }

    public boolean isFallDetected() {
        return fallDetected;
    }

    public void setFallDetected(boolean fallDetected) {
        this.fallDetected = fallDetected;
    }

    public double getGpsLatitude() {
        return gpsLatitude;
    }

    public void setGpsLatitude(double gpsLatitude) {
        this.gpsLatitude = gpsLatitude;
    }

    public double getGpsLongitude() {
        return gpsLongitude;
    }

    public void setGpsLongitude(double gpsLongitude) {
        this.gpsLongitude = gpsLongitude;
    }

    /**
     * Checks if vital signs are within normal ranges
     */
    public boolean isVitalSignsNormal() {
        return heartRate >= 60 && heartRate <= 100 &&
               spo2 >= 95 &&
               temperature >= 36.1 && temperature <= 37.2;
    }

    /**
     * Checks if this is a critical health condition requiring immediate attention
     */
    public boolean isCritical() {
        return heartRate < 50 || heartRate > 120 ||
               spo2 < 90 ||
               temperature > 38.0 ||
               fallDetected;
    }

    @Override
    public String toString() {
        return String.format("HealthData{HR=%d, SpO2=%d, Temp=%.1f°C, BP=%d/%d, Connected=%s, Fall=%s}", 
                heartRate, spo2, temperature, systolicBP, diastolicBP, isConnected, fallDetected);
    }
}