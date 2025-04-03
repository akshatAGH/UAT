/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.RequestLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RequestLogService extends BaseService {
    private final LinkedList<RequestLog> logs = new LinkedList<>();

    public synchronized void addLog(RequestLog log) {
        int MAX_LOGS = 200;
        if (logs.size() >= MAX_LOGS) {
            logs.removeFirst();
        }
        logs.add(log);
    }


    public synchronized List<RequestLog> getFilteredLogs(
            String path, HttpMethod method, LocalDateTime since, int page, int size) {
        ArrayList<RequestLog> filteredLogs = logs.stream()
                .filter(log -> path == null || (log.getUrl() != null && log.getUrl().contains(path)))
                .filter(log -> method == null || log.getMethod().equalsIgnoreCase(String.valueOf(method)))
                .filter(log -> since == null || log.getTimestamp().isAfter(since))
                .skip((long) page * size)
                .limit(size).collect(Collectors.toCollection(ArrayList::new));
        Collections.reverse(filteredLogs);
        return filteredLogs;
    }

    public synchronized void clearLogs() {
        logs.clear();
    }

    public synchronized List<RequestLog> getLogs() {
        Collections.reverse(logs);
        return new LinkedList<>(logs);
    }
}
