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

echo "Performing git pull..."
git pull $REPO_URL
if [ $? -ne 0 ]; then
  echo "Git pull failed. Please check your credentials and repository URL."
  exit 1
fi

# Step 2: Check for a process running on port 8080 and kill it
PORT=8080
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
# Step 3: Run the development_run.sh script
echo "Running development_run.sh..."
sh development_run.sh
if [ $? -ne 0 ]; then
  echo "Failed to run development_run.sh."
  exit 1
fi
sleep 5
# Step 4: Tail the developmentLog.out file
echo "Tailing developmentLog.out..."
tail -f developmentLog.out