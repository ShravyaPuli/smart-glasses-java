package com.synapsear.service;

import com.fazecast.jSerialComm.SerialPort;
import com.synapsear.model.HealthData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Arduino Communication Service
 * 
 * Handles serial communication with Arduino/ESP32 devices.
 * Equivalent to the Arduino communication functions in Python implementation.
 * 
 * @author Shravya Puli
 */
@Service
public class ArduinoService {
    
    private static final Logger logger = LoggerFactory.getLogger(ArduinoService.class);
    private static final int BAUD_RATE = 115200;
    private static final int TIMEOUT = 2000;
    
    private SerialPort activePort;
    private boolean isConnected = false;
    private ExecutorService executorService = Executors.newSingleThreadExecutor();
    private HealthData lastReceivedData = new HealthData();

    /**
     * Get list of available serial ports
     */
    public List<String> getAvailablePorts() {
        List<String> portNames = new ArrayList<>();
        SerialPort[] ports = SerialPort.getCommPorts();
        
        for (SerialPort port : ports) {
            portNames.add(port.getSystemPortName());
            logger.debug("Available port: {}", port.getSystemPortName());
        }
        
        return portNames;
    }

    /**
     * Connect to Arduino on specified port
     */
    public boolean connect(String portName) {
        try {
            if (isConnected && activePort != null) {
                disconnect();
            }

            SerialPort[] ports = SerialPort.getCommPorts();
            SerialPort targetPort = null;
            
            for (SerialPort port : ports) {
                if (port.getSystemPortName().equals(portName)) {
                    targetPort = port;
                    break;
                }
            }

            if (targetPort == null) {
                logger.error("Port {} not found", portName);
                return false;
            }

            targetPort.setBaudRate(BAUD_RATE);
            targetPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, TIMEOUT, 0);

            if (targetPort.openPort()) {
                activePort = targetPort;
                isConnected = true;
                logger.info("Successfully connected to Arduino on port {}", portName);
                
                // Start reading data in background
                startDataReading();
                return true;
            } else {
                logger.error("Failed to open port {}", portName);
                return false;
            }

        } catch (Exception e) {
            logger.error("Error connecting to Arduino: ", e);
            return false;
        }
    }

    /**
     * Disconnect from Arduino
     */
    public void disconnect() {
        try {
            if (activePort != null && activePort.isOpen()) {
                activePort.closePort();
                logger.info("Disconnected from Arduino");
            }
            isConnected = false;
            activePort = null;
        } catch (Exception e) {
            logger.error("Error disconnecting from Arduino: ", e);
        }
    }

    /**
     * Send command to Arduino
     */
    public boolean sendCommand(String command) {
        if (!isConnected || activePort == null) {
            logger.warn("Cannot send command: not connected");
            return false;
        }

        try {
            byte[] commandBytes = (command + "\n").getBytes();
            int bytesWritten = activePort.writeBytes(commandBytes, commandBytes.length);
            logger.debug("Sent command: {} ({} bytes)", command, bytesWritten);
            return bytesWritten > 0;
        } catch (Exception e) {
            logger.error("Error sending command: ", e);
            return false;
        }
    }

    /**
     * Get connection status
     */
    public boolean isConnected() {
        return isConnected && activePort != null && activePort.isOpen();
    }

    /**
     * Get last received health data
     */
    public HealthData getLastHealthData() {
        return lastReceivedData;
    }

    /**
     * Start reading data from Arduino in background thread
     */
    private void startDataReading() {
        CompletableFuture.runAsync(() -> {
            StringBuilder buffer = new StringBuilder();
            byte[] readBuffer = new byte[1024];

            while (isConnected && activePort != null && activePort.isOpen()) {
                try {
                    int bytesRead = activePort.readBytes(readBuffer, readBuffer.length);
                    if (bytesRead > 0) {
                        String data = new String(readBuffer, 0, bytesRead);
                        buffer.append(data);

                        // Process complete lines
                        String bufferStr = buffer.toString();
                        while (bufferStr.contains("\n")) {
                            int newlineIndex = bufferStr.indexOf("\n");
                            String line = bufferStr.substring(0, newlineIndex).trim();
                            bufferStr = bufferStr.substring(newlineIndex + 1);
                            
                            if (!line.isEmpty()) {
                                processDataLine(line);
                            }
                        }
                        buffer = new StringBuilder(bufferStr);
                    }
                    
                    Thread.sleep(100); // Small delay to prevent excessive CPU usage
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    logger.error("Error reading from Arduino: ", e);
                    break;
                }
            }
        }, executorService);
    }

    /**
     * Process received data line from Arduino
     */
    private void processDataLine(String line) {
        try {
            logger.debug("Received: {}", line);
            
            // Parse different types of data based on format
            if (line.startsWith("HR:")) {
                // Heart rate data: HR:85
                int heartRate = Integer.parseInt(line.substring(3).trim());
                lastReceivedData.setHeartRate(heartRate);
            } else if (line.startsWith("SPO2:")) {
                // SpO2 data: SPO2:98
                int spo2 = Integer.parseInt(line.substring(5).trim());
                lastReceivedData.setSpo2(spo2);
            } else if (line.startsWith("TEMP:")) {
                // Temperature data: TEMP:36.5
                double temperature = Double.parseDouble(line.substring(5).trim());
                lastReceivedData.setTemperature(temperature);
            } else if (line.startsWith("FALL:")) {
                // Fall detection: FALL:1 or FALL:0
                boolean fallDetected = line.substring(5).trim().equals("1");
                lastReceivedData.setFallDetected(fallDetected);
            } else if (line.startsWith("GPS:")) {
                // GPS data: GPS:lat,lng
                String[] coords = line.substring(4).trim().split(",");
                if (coords.length >= 2) {
                    double lat = Double.parseDouble(coords[0]);
                    double lng = Double.parseDouble(coords[1]);
                    lastReceivedData.setGpsLatitude(lat);
                    lastReceivedData.setGpsLongitude(lng);
                }
            } else if (line.contains(",")) {
                // Complete sensor data line: HR,SpO2,Temp,Fall
                String[] parts = line.split(",");
                if (parts.length >= 3) {
                    try {
                        int hr = Integer.parseInt(parts[0].trim());
                        int spo2 = Integer.parseInt(parts[1].trim());
                        double temp = Double.parseDouble(parts[2].trim());
                        
                        lastReceivedData.setHeartRate(hr);
                        lastReceivedData.setSpo2(spo2);
                        lastReceivedData.setTemperature(temp);
                        
                        if (parts.length > 3) {
                            boolean fall = parts[3].trim().equals("1");
                            lastReceivedData.setFallDetected(fall);
                        }
                        
                        lastReceivedData.setConnected(true);
                        logger.debug("Updated health data: {}", lastReceivedData);
                    } catch (NumberFormatException e) {
                        logger.warn("Invalid sensor data format: {}", line);
                    }
                }
            }
        } catch (Exception e) {
            logger.error("Error processing data line '{}': ", line, e);
        }
    }
}