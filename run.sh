# Set the JAR file location (adjust the path if necessary)
JAR_FILE=target/mill_mitra-0.0.1-SNAPSHOT.jar

# Run the Spring Boot application in the background with nohup
nohup java -jar $JAR_FILE > nohup.out 2>&1 &

# Print a message indicating that the application is running
echo "Spring Boot application is running in the background."

# Optionally, display the process ID of the running application
echo "Process ID: $!"

