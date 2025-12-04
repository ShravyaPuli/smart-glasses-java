package com.synapsear.service;

import com.synapsear.model.HealthData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Health Monitoring Service
 * 
 * Manages health data monitoring, storage, and analysis.
 * Provides continuous monitoring and alert capabilities.
 * 
 * @author Shravya Puli
 */
@Service
public class HealthMonitoringService {
    
    private static final Logger logger = LoggerFactory.getLogger(HealthMonitoringService.class);
    
    @Autowired
    private ArduinoService arduinoService;
    
    @Autowired
    private TelegramAlertService telegramService;
    
    // Store recent health data for analysis
    private List<HealthData> healthHistory = new CopyOnWriteArrayList<>();
    private static final int MAX_HISTORY_SIZE = 1000;
    
    private HealthData currentHealthData = new HealthData();
    private boolean monitoringActive = true;

    /**
     * Get current health data
     */
    public HealthData getCurrentHealthData() {
        if (arduinoService.isConnected()) {
            HealthData latestData = arduinoService.getLastHealthData();
            if (latestData != null) {
                currentHealthData = latestData;
                currentHealthData.setTimestamp(LocalDateTime.now());
            }
        }
        return currentHealthData;
    }

    /**
     * Get health history
     */
    public List<HealthData> getHealthHistory() {
        return new ArrayList<>(healthHistory);
    }

    /**
     * Add health data to history
     */
    public void addHealthData(HealthData data) {
        if (data == null) return;
        
        data.setTimestamp(LocalDateTime.now());
        healthHistory.add(data);
        
        // Maintain history size limit
        if (healthHistory.size() > MAX_HISTORY_SIZE) {
            healthHistory.remove(0);
        }
        
        currentHealthData = data;
        logger.debug("Added health data: {}", data);
        
        // Check for alerts
        if (monitoringActive) {
            checkHealthAlerts(data);
        }
    }

    /**
     * Periodic health monitoring task - runs every 5 seconds
     */
    @Scheduled(fixedRate = 5000)
    public void monitorHealth() {
        if (!monitoringActive) return;
        
        try {
            HealthData data = getCurrentHealthData();
            if (data != null && data.isConnected()) {
                addHealthData(data);
            }
        } catch (Exception e) {
            logger.error("Error in health monitoring: ", e);
        }
    }

    /**
     * Check for health alerts and trigger notifications
     */
    private void checkHealthAlerts(HealthData data) {
        List<String> alerts = new ArrayList<>();
        
        // Critical heart rate
        if (data.getHeartRate() < 50) {
            alerts.add("🚨 CRITICAL: Low heart rate detected (" + data.getHeartRate() + " BPM)");
        } else if (data.getHeartRate() > 120) {
            alerts.add("🚨 CRITICAL: High heart rate detected (" + data.getHeartRate() + " BPM)");
        }
        
        // Low SpO2
        if (data.getSpo2() < 95 && data.getSpo2() > 0) {
            alerts.add("🚨 CRITICAL: Low blood oxygen detected (" + data.getSpo2() + "%)");
        }
        
        // High temperature
        if (data.getTemperature() > 38.0) {
            alerts.add("🌡️ HIGH TEMPERATURE: Fever detected (" + String.format("%.1f", data.getTemperature()) + "°C)");
        }
        
        // Fall detection
        if (data.isFallDetected()) {
            alerts.add("🚨 EMERGENCY: Fall detected! Location: " + 
                      data.getGpsLatitude() + ", " + data.getGpsLongitude());
        }
        
        // Send alerts if any
        for (String alert : alerts) {
            logger.warn("Health Alert: {}", alert);
            telegramService.sendAlert(alert, data);
        }
    }

    /**
     * Get health status summary
     */
    public String getHealthStatus() {
        HealthData data = getCurrentHealthData();
        if (!data.isConnected()) {
            return "Device not connected";
        }
        
        if (data.isCritical()) {
            return "Critical - Immediate attention required";
        } else if (data.isVitalSignsNormal()) {
            return "Normal - All vital signs within healthy range";
        } else {
            return "Monitoring - Some values outside normal range";
        }
    }

    /**
     * Calculate average heart rate over last N minutes
     */
    public double getAverageHeartRate(int minutes) {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(minutes);
        
        return healthHistory.stream()
                .filter(data -> data.getTimestamp().isAfter(cutoff))
                .filter(data -> data.getHeartRate() > 0)
                .mapToInt(HealthData::getHeartRate)
                .average()
                .orElse(0.0);
    }

    /**
     * Calculate average SpO2 over last N minutes
     */
    public double getAverageSpO2(int minutes) {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(minutes);
        
        return healthHistory.stream()
                .filter(data -> data.getTimestamp().isAfter(cutoff))
                .filter(data -> data.getSpo2() > 0)
                .mapToInt(HealthData::getSpo2)
                .average()
                .orElse(0.0);
    }

    /**
     * Get recent temperature trend
     */
    public String getTemperatureTrend(int minutes) {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(minutes);
        
        List<HealthData> recentData = healthHistory.stream()
                .filter(data -> data.getTimestamp().isAfter(cutoff))
                .filter(data -> data.getTemperature() > 0)
                .toList();
        
        if (recentData.size() < 2) {
            return "Insufficient data";
        }
        
        double firstTemp = recentData.get(0).getTemperature();
        double lastTemp = recentData.get(recentData.size() - 1).getTemperature();
        double difference = lastTemp - firstTemp;
        
        if (Math.abs(difference) < 0.2) {
            return "Stable";
        } else if (difference > 0) {
            return "Increasing";
        } else {
            return "Decreasing";
        }
    }

    /**
     * Enable/disable monitoring
     */
    public void setMonitoringActive(boolean active) {
        this.monitoringActive = active;
        logger.info("Health monitoring {}", active ? "enabled" : "disabled");
    }

    /**
     * Check if monitoring is active
     */
    public boolean isMonitoringActive() {
        return monitoringActive;
    }
}