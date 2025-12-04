# SynapseAR - Java Implementation

## Augmented Reality Healthcare Assistant - Java Version

**Created by Shravya Puli**  
**GitHub: [https://github.com/ShravyaPuli](https://github.com/ShravyaPuli)**

---

## Overview

This is the **Java implementation** of the SynapseAR project, converted from the original Python version. SynapseAR is an innovative augmented reality healthcare assistant designed to enhance elderly care through real-time health monitoring, AI-powered predictions, and automated alert systems.

### Key Features Converted to Java

- **Spring Boot Web Application** (replacing Flask)
- **OpenCV Computer Vision** (using OpenCV4J)
- **Telegram Bot Integration** (using TelegramBots API)
- **Machine Learning Predictions** (using Weka ML library)
- **Serial Communication** (using jSerialComm)
- **Real-time Health Monitoring**
- **Gesture Detection and Recognition**
- **Emergency Alert System**

---

## Technology Stack

### Core Frameworks
- **Spring Boot 3.2.0** - Web application framework
- **Maven** - Dependency management and build tool
- **Java 17** - Programming language
- **Thymeleaf** - Template engine for web pages

### Libraries and Dependencies
- **OpenCV 4.8.0** - Computer vision and image processing
- **TelegramBots 6.8.0** - Telegram bot API integration
- **jSerialComm 2.10.4** - Serial communication with Arduino/ESP32
- **Weka 3.8.6** - Machine learning algorithms
- **Jackson** - JSON processing
- **SLF4J + Logback** - Logging framework

---

## Project Structure

```
java-version/
├── src/main/java/com/synapsear/
│   ├── SynapseARApplication.java          # Main Spring Boot application
│   ├── controller/
│   │   └── SynapseWebController.java      # Web routes and API endpoints
│   ├── model/
│   │   └── HealthData.java                # Health data model
│   └── service/
│       ├── ArduinoService.java            # Serial communication
│       ├── ComputerVisionService.java     # OpenCV operations
│       ├── HealthMonitoringService.java   # Health monitoring logic
│       ├── PredictionService.java         # ML predictions
│       └── TelegramAlertService.java      # Telegram bot functionality
├── src/main/resources/
│   ├── application.properties             # Application configuration
│   └── templates/                         # HTML templates (Thymeleaf)
├── pom.xml                               # Maven dependencies
└── README-Java.md                       # This file
```

---

## Setup and Installation

### Prerequisites
- **Java 17** or higher
- **Maven 3.6+**
- **Arduino IDE** (for hardware programming)
- **Git**

### 1. Clone the Repository
```bash
git clone https://github.com/ShravyaPuli/SYNAPSE-AR.git
cd SYNAPSE-AR/java-version
```

### 2. Configure Application
Edit `src/main/resources/application.properties`:

```properties
# Telegram Bot Configuration (replace with your bot details)
telegram.bot.token=YOUR_BOT_TOKEN
telegram.bot.username=YOUR_BOT_USERNAME
telegram.chat.id=YOUR_GROUP_CHAT_ID

# Server Port (default: 8081)
server.port=8081
```

### 3. Build the Project
```bash
mvn clean install
```

### 4. Run the Application
```bash
mvn spring-boot:run
```

Or run the JAR file:
```bash
java -jar target/synapse-ar-java-1.0.0.jar
```

The application will start on `http://localhost:8081`

---

## Hardware Setup

The Java version uses the same hardware setup as the Python version:

### Required Components
- **ESP32 Microcontroller**
- **OLED Display** (SSD1306)
- **Heart Rate & SpO2 Sensor**
- **Temperature Sensor**
- **GPS Module** (NEO-6M)
- **Ultrasonic Sensor** (for obstacle detection)
- **Accelerometer** (for fall detection)
- **Buzzer** (for alerts)

### Arduino Code
Use the same Arduino `.ino` files from the original project:
- `ar.ino` - Main AR firmware
- `mpu6050.ino` - Accelerometer code
- `mix.ino` - Combined sensor code

---

## API Endpoints

### Health Monitoring
- `GET /` - Main dashboard
- `GET /health` - Health monitoring page
- `GET /api/health-data` - Get current health data (JSON)
- `POST /api/connect` - Connect to Arduino device
- `POST /api/disconnect` - Disconnect from Arduino device

### Predictions
- `POST /api/predict/hypertension` - Predict hypertension risk
- `POST /api/predict/cardiac-arrest` - Predict cardiac arrest risk
- `POST /api/predict/anxiety` - Predict anxiety level

### Device Management
- `GET /api/ports` - List available serial ports

---

## Configuration Options

### Health Monitoring Thresholds
```properties
health.threshold.temperature.high=38.0
health.threshold.heart-rate.high=120
health.threshold.heart-rate.low=50
health.threshold.spo2.low=95
```

### Alert Cooldown Periods (seconds)
```properties
health.alert.cooldown.temperature=300
health.alert.cooldown.heart-rate=180
health.alert.cooldown.spo2=300
health.alert.cooldown.fall=60
```

### Computer Vision Settings
```properties
cv.camera.index=0
cv.gesture.detection.enabled=true
cv.gesture.sensitivity=0.7
```

---

## Telegram Bot Commands

Set up your Telegram bot and use these commands:

- `/start` - Initialize the bot
- `/help` - Show help message
- `/status` - Check monitoring status
- `/thresholds` - View alert thresholds
- `/startmonitoring` - Start health monitoring
- `/stopmonitoring` - Stop health monitoring
- `/healthdata` - Get current health data

---

## Machine Learning Features

The Java version implements rule-based ML predictions using Weka:

### Supported Predictions
1. **Hypertension Risk Assessment**
   - Based on heart rate and blood pressure
   - Returns probability score (0.0 - 1.0)

2. **Cardiac Arrest Risk Detection**
   - Analyzes multiple vital signs
   - Considers critical thresholds

3. **Anxiety Level Prediction**
   - Uses heart rate and physiological indicators
   - Returns anxiety level (Low/Moderate/High)

### Model Training
The system uses rule-based fallback when ML models are not available:
- Implement your own training data in `PredictionService`
- Replace rule-based logic with trained Weka models
- Save/load models using Weka's serialization

---

## Development and Customization

### Adding New Features
1. **Create new service classes** in `com.synapsear.service`
2. **Add controller endpoints** in `SynapseWebController`
3. **Update the data model** in `HealthData.java`
4. **Configure properties** in `application.properties`

### Logging
Logs are configured in `application.properties`:
```properties
logging.level.com.synapsear=DEBUG
logging.file.name=logs/synapse-ar.log
```

### Building for Production
```bash
mvn clean package -Dmaven.test.skip=true
java -jar target/synapse-ar-java-1.0.0.jar --spring.profiles.active=prod
```

---

## Comparison with Python Version

| Feature | Python Implementation | Java Implementation |
|---------|----------------------|-------------------|
| Web Framework | Flask | Spring Boot |
| Computer Vision | OpenCV + MediaPipe | OpenCV4J |
| Machine Learning | scikit-learn + joblib | Weka |
| Telegram Bot | pyTelegramBotAPI | TelegramBots |
| Serial Communication | pySerial | jSerialComm |
| Template Engine | Jinja2 | Thymeleaf |

---

## Troubleshooting

### Common Issues

1. **Serial Port Connection**
   ```
   Error: Port not found
   Solution: Check available ports with GET /api/ports
   ```

2. **Camera Not Working**
   ```
   Error: Camera initialization failed
   Solution: Change cv.camera.index in application.properties
   ```

3. **Telegram Bot Not Responding**
   ```
   Error: Bot token invalid
   Solution: Verify telegram.bot.token in configuration
   ```

4. **OpenCV Loading Issues**
   ```
   Error: OpenCV native library not found
   Solution: Ensure OpenCV4J dependency is correctly loaded
   ```

---

## Contributing

This Java implementation was created by **Shravya Puli** as part of the SynapseAR project conversion.

### How to Contribute
1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests if applicable
5. Submit a pull request

---

## License

This project is created by **Shravya Puli**. 

---

## Contact and Support

- **Creator**: Shravya Puli
- **GitHub**: [https://github.com/ShravyaPuli](https://github.com/ShravyaPuli)
- **Project Repository**: [https://github.com/ShravyaPuli/SYNAPSE-AR](https://github.com/ShravyaPuli/SYNAPSE-AR)

For issues and support, please create an issue on the GitHub repository.

---

## Future Enhancements

- [ ] Integration with Google Gemini AI for medicine recognition
- [ ] Advanced gesture recognition using MediaPipe Java bindings
- [ ] Real-time video streaming for remote monitoring
- [ ] Mobile application companion
- [ ] Cloud-based data storage and analytics
- [ ] Integration with hospital management systems

---

**SynapseAR Java - Bringing Advanced Healthcare Technology to the Java Ecosystem**

*Created with ❤️ by Shravya Puli*