#!/bin/bash

#
# Copyright (c) Uphead Management 2024.  All rights reserved.
# No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
# including photocopying, recording, or other electronic or mechanical methods.
#

PORT=9000
PID=$(lsof -ti :$PORT)
if [ -n "$PID" ]; then
  echo "Killing process running on port $PORT (PID: $PID)..."
  kill -9 $PID
  if [ $? -ne 0 ]; then
    echo "Failed to kill process $PID."
    exit 1
  fi
else
  echo "No process running on port $PORT."
fi
sleep 5

echo "Running run.sh..."
sh run.sh
if [ $? -ne 0 ]; then
  echo "Failed to run run.sh."
  exit 1
fi


sleep 5

# Tail the nohup.out file to see the application logs
echo "Tailing nohup.out..."
#tail -f nohup.out
exit 0


