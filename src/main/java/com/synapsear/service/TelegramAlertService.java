package com.synapsear.service;

import com.synapsear.model.HealthData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Telegram Alert Service
 * 
 * Handles Telegram bot operations for sending health alerts and notifications.
 * Equivalent to the telegram_alerts.py functionality.
 * 
 * @author Shravya Puli
 */
@Service
public class TelegramAlertService extends TelegramLongPollingBot {
    
    private static final Logger logger = LoggerFactory.getLogger(TelegramAlertService.class);
    
    @Value("${telegram.bot.token:7611464404:AAHng-spGfoE86FwGa_G9JcQy0Hx4TawMMw}")
    private String botToken;
    
    @Value("${telegram.bot.username:SynapseARBot}")
    private String botUsername;
    
    @Value("${telegram.chat.id:-4736660190}")
    private String groupChatId;
    
    // Alert thresholds
    private static final double TEMP_HIGH_THRESHOLD = 38.0;
    private static final int HR_HIGH_THRESHOLD = 120;
    private static final int HR_LOW_THRESHOLD = 50;
    private static final int SPO2_LOW_THRESHOLD = 95;
    
    // Cooldown periods (in seconds)
    private static final long TEMP_ALERT_COOLDOWN = 300; // 5 minutes
    private static final long HR_ALERT_COOLDOWN = 180;   // 3 minutes
    private static final long SPO2_ALERT_COOLDOWN = 300; // 5 minutes
    private static final long FALL_ALERT_COOLDOWN = 60;  // 1 minute
    
    // Store last alert times
    private final Map<String, Long> lastAlerts = new ConcurrentHashMap<>();
    
    private boolean monitoringActive = false;
    private HealthData currentHealthData = new HealthData();

    @PostConstruct
    public void initialize() {
        logger.info("Telegram Alert Service initialized");
        logger.info("Bot Username: {}", botUsername);
        logger.info("Group Chat ID: {}", groupChatId);
    }

    @Override
    public String getBotUsername() {
        return botUsername;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String messageText = update.getMessage().getText();
            String chatId = update.getMessage().getChatId().toString();
            
            logger.info("Received message: '{}' from chat: {}", messageText, chatId);
            
            handleCommand(messageText, chatId);
        }
    }

    /**
     * Handle incoming Telegram commands
     */
    private void handleCommand(String command, String chatId) {
        String response;
        
        switch (command.toLowerCase()) {
            case "/start":
                response = "🏥 *SynapseAR Healthcare Assistant*\n\n" +
                          "Created by *Shravya Puli*\n" +
                          "GitHub: https://github.com/ShravyaPuli\n\n" +
                          "Welcome to the healthcare monitoring system!\n\n" +
                          "Available commands:\n" +
                          "/help - Show this help message\n" +
                          "/status - Check monitoring status\n" +
                          "/thresholds - View alert thresholds\n" +
                          "/startmonitoring - Start health monitoring\n" +
                          "/stopmonitoring - Stop health monitoring\n" +
                          "/healthdata - Get current health data";
                break;
                
            case "/help":
                response = "🆘 *SynapseAR Help*\n\n" +
                          "*Commands:*\n" +
                          "• `/start` - Initialize the bot\n" +
                          "• `/status` - Check monitoring status\n" +
                          "• `/thresholds` - View alert thresholds\n" +
                          "• `/startmonitoring` - Start health monitoring\n" +
                          "• `/stopmonitoring` - Stop health monitoring\n" +
                          "• `/healthdata` - Get current health data\n\n" +
                          "*Automatic Alerts:*\n" +
                          "• High/Low heart rate\n" +
                          "• Low blood oxygen (SpO2)\n" +
                          "• High temperature (fever)\n" +
                          "• Fall detection\n\n" +
                          "Created by Shravya Puli";
                break;
                
            case "/status":
                response = getStatusMessage();
                break;
                
            case "/thresholds":
                response = getThresholdsMessage();
                break;
                
            case "/startmonitoring":
                monitoringActive = true;
                response = "✅ Health monitoring started!\n\n" +
                          "The system will now send alerts for:\n" +
                          "• Critical health conditions\n" +
                          "• Fall detection\n" +
                          "• Abnormal vital signs";
                break;
                
            case "/stopmonitoring":
                monitoringActive = false;
                response = "⏹️ Health monitoring stopped.\n\n" +
                          "No automatic alerts will be sent until monitoring is restarted.";
                break;
                
            case "/healthdata":
                response = getCurrentHealthDataMessage();
                break;
                
            default:
                response = "❓ Unknown command. Type /help for available commands.";
                break;
        }
        
        sendMessage(chatId, response);
    }

    /**
     * Send alert message
     */
    public void sendAlert(String alertMessage, HealthData healthData) {
        if (!monitoringActive) {
            return;
        }
        
        // Check cooldown for this type of alert
        String alertType = extractAlertType(alertMessage);
        if (isInCooldown(alertType)) {
            logger.debug("Alert '{}' is in cooldown period", alertType);
            return;
        }
        
        // Update last alert time
        lastAlerts.put(alertType, System.currentTimeMillis());
        
        String fullMessage = formatAlertMessage(alertMessage, healthData);
        sendMessage(groupChatId, fullMessage);
        
        logger.info("Sent alert: {}", alertMessage);
    }

    /**
     * Send message to specific chat
     */
    private void sendMessage(String chatId, String messageText) {
        try {
            SendMessage message = new SendMessage();
            message.setChatId(chatId);
            message.setText(messageText);
            message.setParseMode("Markdown");
            
            execute(message);
        } catch (TelegramApiException e) {
            logger.error("Error sending Telegram message: ", e);
        }
    }

    /**
     * Format alert message with health data
     */
    private String formatAlertMessage(String alertMessage, HealthData healthData) {
        StringBuilder message = new StringBuilder();
        
        message.append("🚨 *HEALTH ALERT* 🚨\n\n");
        message.append(alertMessage).append("\n\n");
        
        message.append("📊 *Current Vital Signs:*\n");
        message.append("❤️ Heart Rate: ").append(healthData.getHeartRate()).append(" BPM\n");
        message.append("🫁 SpO2: ").append(healthData.getSpo2()).append("%\n");
        message.append("🌡️ Temperature: ").append(String.format("%.1f", healthData.getTemperature())).append("°C\n");
        
        if (healthData.getGpsLatitude() != 0 && healthData.getGpsLongitude() != 0) {
            message.append("📍 Location: ").append(healthData.getGpsLatitude())
                   .append(", ").append(healthData.getGpsLongitude()).append("\n");
        }
        
        message.append("⏰ Time: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        
        return message.toString();
    }

    /**
     * Extract alert type from message for cooldown tracking
     */
    private String extractAlertType(String alertMessage) {
        if (alertMessage.contains("heart rate")) return "heart_rate";
        if (alertMessage.contains("temperature") || alertMessage.contains("fever")) return "temperature";
        if (alertMessage.contains("oxygen") || alertMessage.contains("SpO2")) return "spo2";
        if (alertMessage.contains("fall")) return "fall";
        return "general";
    }

    /**
     * Check if alert type is in cooldown period
     */
    private boolean isInCooldown(String alertType) {
        Long lastAlertTime = lastAlerts.get(alertType);
        if (lastAlertTime == null) {
            return false;
        }
        
        long cooldownPeriod = getCooldownPeriod(alertType);
        long timeSinceLastAlert = System.currentTimeMillis() - lastAlertTime;
        
        return timeSinceLastAlert < (cooldownPeriod * 1000);
    }

    /**
     * Get cooldown period for alert type
     */
    private long getCooldownPeriod(String alertType) {
        switch (alertType) {
            case "heart_rate": return HR_ALERT_COOLDOWN;
            case "temperature": return TEMP_ALERT_COOLDOWN;
            case "spo2": return SPO2_ALERT_COOLDOWN;
            case "fall": return FALL_ALERT_COOLDOWN;
            default: return 60; // Default 1 minute
        }
    }

    /**
     * Get status message
     */
    private String getStatusMessage() {
        return "📊 *SynapseAR Status*\n\n" +
               "🔄 Monitoring: " + (monitoringActive ? "✅ Active" : "❌ Inactive") + "\n" +
               "🤖 Bot: ✅ Online\n" +
               "📱 Connection: " + (currentHealthData.isConnected() ? "✅ Connected" : "❌ Disconnected") + "\n\n" +
               "Created by *Shravya Puli*\n" +
               "GitHub: https://github.com/ShravyaPuli";
    }

    /**
     * Get thresholds message
     */
    private String getThresholdsMessage() {
        return "⚠️ *Alert Thresholds*\n\n" +
               "❤️ *Heart Rate:*\n" +
               "   • Low: < " + HR_LOW_THRESHOLD + " BPM\n" +
               "   • High: > " + HR_HIGH_THRESHOLD + " BPM\n\n" +
               "🫁 *Blood Oxygen (SpO2):*\n" +
               "   • Low: < " + SPO2_LOW_THRESHOLD + "%\n\n" +
               "🌡️ *Temperature:*\n" +
               "   • High: > " + TEMP_HIGH_THRESHOLD + "°C\n\n" +
               "🚨 *Emergency:*\n" +
               "   • Fall Detection: Immediate alert\n\n" +
               "⏰ *Cooldown Periods:*\n" +
               "   • Heart Rate: " + HR_ALERT_COOLDOWN + "s\n" +
               "   • Temperature: " + TEMP_ALERT_COOLDOWN + "s\n" +
               "   • SpO2: " + SPO2_ALERT_COOLDOWN + "s\n" +
               "   • Fall: " + FALL_ALERT_COOLDOWN + "s";
    }

    /**
     * Get current health data message
     */
    private String getCurrentHealthDataMessage() {
        if (!currentHealthData.isConnected()) {
            return "❌ *Device Not Connected*\n\n" +
                   "Cannot retrieve health data. Please ensure the device is connected.";
        }
        
        return "📊 *Current Health Data*\n\n" +
               "❤️ Heart Rate: " + currentHealthData.getHeartRate() + " BPM\n" +
               "🫁 SpO2: " + currentHealthData.getSpo2() + "%\n" +
               "🌡️ Temperature: " + String.format("%.1f", currentHealthData.getTemperature()) + "°C\n" +
               "📍 GPS: " + currentHealthData.getGpsLatitude() + ", " + currentHealthData.getGpsLongitude() + "\n" +
               "⏰ Last Update: " + (currentHealthData.getTimestamp() != null ? 
                   currentHealthData.getTimestamp().format(DateTimeFormatter.ofPattern("HH:mm:ss")) : "N/A") + "\n\n" +
               "Status: " + (currentHealthData.isVitalSignsNormal() ? "✅ Normal" : "⚠️ Attention Needed");
    }

    /**
     * Update current health data
     */
    public void updateHealthData(HealthData healthData) {
        this.currentHealthData = healthData;
    }

    /**
     * Set monitoring status
     */
    public void setMonitoringActive(boolean active) {
        this.monitoringActive = active;
    }

    /**
     * Check if monitoring is active
     */
    public boolean isMonitoringActive() {
        return monitoringActive;
    }
}