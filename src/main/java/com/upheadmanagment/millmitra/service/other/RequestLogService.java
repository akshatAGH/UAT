/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.other;

import com.upheadmanagment.millmitra.dto.request_response.setting.RequestLog;
import com.upheadmanagment.millmitra.service.BaseService;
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

    /**
     * addLog - Adds a new request log.
     * <p>
     * Logic:
     * This method adds a new log to the list. If the maximum log size is reached, it removes the oldest log.
     *
     * @param log The request log to be added.
     */
    public synchronized void addLog(RequestLog log) {
        int MAX_LOGS = 200;
        if (logs.size() >= MAX_LOGS) {
            logs.removeFirst();
        }
        logs.add(log);
    }

    /**
     * getFilteredLogs - Retrieves filtered logs based on criteria.
     * <p>
     * Logic:
     * This method filters logs by path, HTTP method, and timestamp. It also supports pagination.
     *
     * @param path   The URL path to filter logs.
     * @param method The HTTP method to filter logs.
     * @param since  The timestamp to filter logs from.
     * @param page   The page number for pagination.
     * @param size   The number of logs per page.
     * @return A list of filtered request logs.
     */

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

    /**
     * clearLogs - Clears all stored logs.
     * <p>
     * Logic:
     * This method removes all logs from the list.
     */
    public synchronized void clearLogs() {
        logs.clear();
    }

    /**
     * getLogs - Retrieves all logs in reverse order.
     * <p>
     * Logic:
     * This method returns all logs in reverse chronological order.
     *
     * @return A list of all request logs.
     */
    public synchronized List<RequestLog> getLogs() {
        Collections.reverse(logs);
        return new LinkedList<>(logs);
    }
}
