#!/bin/bash

#
# Copyright (c) Uphead Management 2024.  All rights reserved.
# No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
# including photocopying, recording, or other electronic or mechanical methods.
#

# Step 1: Perform git pull with Personal Access Token (PAT)
GIT_USERNAME="UpheadStrategy"
GIT_TOKEN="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"
REPO_URL="https://$GIT_USERNAME:$GIT_TOKEN@github.com/UpheadStrategy/millmitra.git"
BRANCH="Production"

echo "Performing git pull..."
git pull origin $BRANCH $REPO_URL
if [ $? -ne 0 ]; then
  echo "Git pull failed. Please check your credentials and repository URL."
  exit 1
fi

# Step 2: Check for a process running on port 9000 and kill it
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
# Step 3: Run the run.sh script
echo "Running run.sh..."
sh run.sh
if [ $? -ne 0 ]; then
  echo "Failed to run run.sh."
  exit 1
fi
sleep 5
# Step 4: Tail the productionLog.out file
echo "Tailing productionLog.out..."
tail -f productionLog.out