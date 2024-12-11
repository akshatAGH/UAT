#!/bin/bash

# Set the JAR file location (adjust the path if necessary)
JAR_FILE=target/mill_mitra-0.0.1-SNAPSHOT.jar

# Run mvn clean package to build the application
echo "Building the application using mvn clean package..."
mvn clean package

# Check if the JAR file exists before running it
if [ -f "$JAR_FILE" ]; then
  # Run the Spring Boot application in the background with nohup
  echo "Starting the Spring Boot application..."
  nohup java -jar $JAR_FILE > nohup.out 2>&1 &

  # Print a message indicating that the application is running
  echo "Spring Boot application is running in the background."

  # Optionally, display the process ID of the running application
  echo "Process ID: $!"
else
  echo "JAR file not found! Build might have failed."
fi
