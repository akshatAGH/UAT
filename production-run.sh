#!/bin/bash

#
# Copyright (c) Uphead Management 2024.  All rights reserved.
# No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
# including photocopying, recording, or other electronic or mechanical methods.
#

JAR_FILE=target/mill_mitra-0.0.1-SNAPSHOT.jar
PORT=9000

# Kill any existing process running on the defined port
PID=$(lsof -ti :$PORT)
if [ -n "$PID" ]; then
  kill -9 $PID || exit 1
fi

sleep 5

# Build the Spring Boot application
mvn clean package -DskipTests -Dspring.profiles.active=prod || exit 1

# Run the application if the JAR file exists
if [ -f "$JAR_FILE" ]; then
  nohup java -jar $JAR_FILE --spring.profiles.active=prod > nohup.out 2>&1 &
  echo "Process ID: $!"
else
  exit 1
fi

exit 0