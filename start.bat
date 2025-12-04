@echo off

REM SynapseAR Java Startup Script for Windows
REM Created by Shravya Puli

echo ===============================================
echo     SynapseAR Healthcare Assistant - Java
echo     Created by Shravya Puli
echo     GitHub: https://github.com/ShravyaPuli
echo ===============================================

REM Check if Java is installed
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ❌ Java is not installed or not in PATH
    echo Please install Java 17 or higher
    pause
    exit /b 1
)

REM Check if Maven is installed
mvn -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ❌ Maven is not installed or not in PATH
    echo Please install Maven 3.6 or higher
    pause
    exit /b 1
)

echo 🔨 Building the application...
mvn clean package -q -Dmaven.test.skip=true

if %errorlevel% equ 0 (
    echo ✅ Build successful!
    echo 🚀 Starting SynapseAR Healthcare Assistant...
    echo 📱 Web interface will be available at: http://localhost:8081
    echo.
    java -jar target\synapse-ar-java-1.0.0.jar
) else (
    echo ❌ Build failed! Please check the error messages above.
    pause
    exit /b 1
)

pause