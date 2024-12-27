#!/bin/bash

#
# Copyright (c) Uphead Management 2024.  All rights reserved.
# No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
# including photocopying, recording, or other electronic or mechanical methods.
#

# Start the Spring Boot application using mvn spring-boot:run
echo "Starting the Spring Boot application using mvn spring-boot:run..."
nohup mvn spring-boot:run > developmentLog.out 2>&1 &

# Get the process ID of the last background command
PID=$!

# Wait briefly to check if the process is still running
sleep 5
if ps -p $PID > /dev/null; then
  echo "Spring Boot application is running in the background."
  echo "Process ID: $PID"
  echo "Logs are being written to developmentLog.out"
  echo "tail -f developmentLog.out"
else
  echo "Failed to start the application. Check the logs for more details: productionLog.out"
fi
