#!/bin/bash

# SynapseAR Java Startup Script
# Created by Shravya Puli

echo "==============================================="
echo "    SynapseAR Healthcare Assistant - Java"
echo "    Created by Shravya Puli"
echo "    GitHub: https://github.com/ShravyaPuli"
echo "==============================================="

# Check if Java is installed
if ! command -v java &> /dev/null; then
    echo "❌ Java is not installed or not in PATH"
    echo "Please install Java 17 or higher"
    exit 1
fi

# Check Java version
JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}')
echo "☕ Using Java version: $JAVA_VERSION"

# Check if Maven is installed
if ! command -v mvn &> /dev/null; then
    echo "❌ Maven is not installed or not in PATH"
    echo "Please install Maven 3.6 or higher"
    exit 1
fi

echo "🔨 Building the application..."
mvn clean package -q -Dmaven.test.skip=true

if [ $? -eq 0 ]; then
    echo "✅ Build successful!"
    echo "🚀 Starting SynapseAR Healthcare Assistant..."
    echo "📱 Web interface will be available at: http://localhost:8081"
    echo ""
    java -jar target/synapse-ar-java-1.0.0.jar
else
    echo "❌ Build failed! Please check the error messages above."
    exit 1
fi