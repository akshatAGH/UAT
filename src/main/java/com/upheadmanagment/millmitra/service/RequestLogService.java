/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.RequestLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.*;

@Slf4j
@Service
public class RequestLogService extends BaseService {
    private final LinkedList<RequestLog> logs = new LinkedList<>();

    public synchronized void addLog(RequestLog log) {
        int MAX_LOGS = 1000;
        if (logs.size() >= MAX_LOGS) {
            logs.removeFirst();
        }
        logs.add(log);
    }

    public List<RequestLog> getLogs() {
        return new LinkedList<>(logs);
    }
}
