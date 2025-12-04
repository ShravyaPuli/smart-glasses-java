package com.synapsear.controller;

import com.synapsear.model.HealthData;
import com.synapsear.service.ArduinoService;
import com.synapsear.service.HealthMonitoringService;
import com.synapsear.service.PredictionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Main Web Controller for SynapseAR
 * 
 * Handles all web routes and API endpoints for the healthcare monitoring system.
 * Equivalent to the Flask routes in the Python implementation.
 * 
 * @author Shravya Puli
 */
@Controller
public class SynapseWebController {
    
    private static final Logger logger = LoggerFactory.getLogger(SynapseWebController.class);
    
    @Autowired
    private ArduinoService arduinoService;
    
    @Autowired
    private HealthMonitoringService healthService;
    
    @Autowired
    private PredictionService predictionService;

    @GetMapping("/")
    public String index(Model model) {
        logger.info("Serving index page");
        model.addAttribute("title", "SynapseAR - Healthcare Assistant");
        model.addAttribute("creator", "Shravya Puli");
        return "index";
    }

    @GetMapping("/health")
    public String health(Model model) {
        logger.info("Serving health monitoring page");
        HealthData currentData = healthService.getCurrentHealthData();
        model.addAttribute("healthData", currentData);
        return "health";
    }

    @GetMapping("/heart-rate")
    public String heartRate(Model model) {
        logger.info("Serving heart rate page");
        return "heart_rate";
    }

    @GetMapping("/spo2")
    public String spo2(Model model) {
        logger.info("Serving SpO2 page");
        return "spo2";
    }

    @GetMapping("/predictions")
    public String predictions(Model model) {
        logger.info("Serving predictions page");
        return "predictions";
    }

    @GetMapping("/medicines")
    public String medicines(Model model) {
        logger.info("Serving medicines page");
        return "medicines";
    }

    @GetMapping("/schedule")
    public String schedule(Model model) {
        logger.info("Serving schedule page");
        return "schedule";
    }

    @GetMapping("/emergency")
    public String emergency(Model model) {
        logger.info("Serving emergency page");
        return "emergency";
    }

    @GetMapping("/gesture")
    public String gesture(Model model) {
        logger.info("Serving gesture detection page");
        return "gesture";
    }

    @GetMapping("/gps")
    public String gps(Model model) {
        logger.info("Serving GPS tracking page");
        return "gps";
    }

    // API Endpoints

    @PostMapping("/api/connect")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> connectDevice(@RequestBody Map<String, String> request) {
        String port = request.get("port");
        Map<String, Object> response = new HashMap<>();
        
        try {
            boolean connected = arduinoService.connect(port);
            response.put("status", connected ? "success" : "error");
            response.put("message", connected ? "Connected successfully" : "Failed to connect");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error connecting to device: ", e);
            response.put("status", "error");
            response.put("message", "Connection error: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PostMapping("/api/disconnect")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> disconnectDevice() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            arduinoService.disconnect();
            response.put("status", "success");
            response.put("message", "Disconnected successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error disconnecting device: ", e);
            response.put("status", "error");
            response.put("message", "Disconnection error: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/api/health-data")
    @ResponseBody
    public ResponseEntity<HealthData> getHealthData() {
        try {
            HealthData data = healthService.getCurrentHealthData();
            return ResponseEntity.ok(data);
        } catch (Exception e) {
            logger.error("Error getting health data: ", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/api/ports")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getAvailablePorts() {
        Map<String, Object> response = new HashMap<>();
        try {
            response.put("ports", arduinoService.getAvailablePorts());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error getting ports: ", e);
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PostMapping("/api/predict/hypertension")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> predictHypertension(@RequestBody HealthData healthData) {
        Map<String, Object> response = new HashMap<>();
        try {
            double prediction = predictionService.predictHypertension(healthData);
            response.put("prediction", prediction);
            response.put("risk", prediction > 0.5 ? "High" : "Low");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error predicting hypertension: ", e);
            response.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PostMapping("/api/predict/cardiac-arrest")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> predictCardiacArrest(@RequestBody HealthData healthData) {
        Map<String, Object> response = new HashMap<>();
        try {
            double prediction = predictionService.predictCardiacArrest(healthData);
            response.put("prediction", prediction);
            response.put("risk", prediction > 0.5 ? "High" : "Low");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error predicting cardiac arrest: ", e);
            response.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PostMapping("/api/predict/anxiety")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> predictAnxiety(@RequestBody HealthData healthData) {
        Map<String, Object> response = new HashMap<>();
        try {
            double prediction = predictionService.predictAnxiety(healthData);
            response.put("prediction", prediction);
            response.put("level", prediction > 0.7 ? "High" : prediction > 0.4 ? "Moderate" : "Low");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error predicting anxiety: ", e);
            response.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}