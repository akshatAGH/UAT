/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.setting.schedule;

import com.upheadmanagment.millmitra.annotation.DynamicScheduler;
import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
import com.upheadmanagment.millmitra.repository.setting.SchedulerPropertiesRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

@Slf4j
@Service
public class DynamicSchedulerService {

    private final ConcurrentHashMap<SchedulerPropertyEnum, ScheduledFuture<?>> schedulerTasks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<SchedulerPropertyEnum, Boolean> schedulerStatuses = new ConcurrentHashMap<>();
    @Autowired
    private ApplicationContext applicationContext;
    @Autowired
    private SchedulerPropertiesRepo schedulerPropertiesRepo;
    @Autowired
    private TaskScheduler taskScheduler;

    /**
     * Get all scheduler statuses
     */
    public List<DynamicSchedulerRecord> getAllSchedulerStatus() {
        List<DynamicSchedulerRecord> statusList = new ArrayList<>();
        for (SchedulerPropertyEnum scheduler : SchedulerPropertyEnum.values()) {
            boolean isActive = schedulerStatuses.getOrDefault(scheduler, false);
            statusList.add(new DynamicSchedulerRecord(scheduler.name(), isActive));
        }
        return statusList;
    }

    /**
     * Start a scheduler dynamically
     */
    public void startScheduler(SchedulerPropertyEnum schedulerName) {
        stopScheduler(schedulerName);

        Optional<String> cronExpression = schedulerPropertiesRepo.findCronExpressionByProperty(schedulerName);
        if (cronExpression.isEmpty()) {
            log.warn("Cron expression not found for {}", schedulerName);
            return;
        }

        scheduleTask(schedulerName, cronExpression.get());
    }

    /**
     * Fetches and schedules the method dynamically using TaskScheduler.
     */
    private void scheduleTask(SchedulerPropertyEnum schedulerName, String cron) {
        Map<String, Object> beans = applicationContext.getBeansWithAnnotation(Service.class);

        for (Object bean : beans.values()) {
            for (Method method : bean.getClass().getDeclaredMethods()) {
                if (method.isAnnotationPresent(DynamicScheduler.class)) {
                    DynamicScheduler annotation = method.getAnnotation(DynamicScheduler.class);
                    if (Objects.isNull(annotation)) {
                        log.warn("DynamicScheduler annotation not found on method: {}", method.getName());
                        continue;
                    }
                    if (Arrays.asList(annotation.value()).contains(schedulerName)) {
                        ScheduledFuture<?> future = taskScheduler.schedule(() -> invokeMethod(bean, method),
                                new CronTrigger(cron));
                        if (Objects.isNull(future)) {
                            log.error("Failed to schedule task for {} with cron: {}", schedulerName, cron);
                            return;
                        }
                        schedulerTasks.put(schedulerName, future);
                        schedulerStatuses.put(schedulerName, true);
//                        log.info("Started scheduler: {} with cron: {}", schedulerName, cron);
                    }
                }
            }
        }
    }

    /**
     * Stop a running scheduler.
     */
    public void stopScheduler(SchedulerPropertyEnum schedulerName) {
        ScheduledFuture<?> future = schedulerTasks.remove(schedulerName);
        if (future != null) {
            future.cancel(false);
            schedulerStatuses.put(schedulerName, false);
            log.info("Stopped scheduler: {}", schedulerName);
        } else {
            log.warn("Scheduler {} is not running.", schedulerName);
        }
    }

    /**
     * Invoke method dynamically.
     */
    private void invokeMethod(Object bean, Method method) {
        try {
            method.setAccessible(true);
            method.invoke(bean);
            log.info("Successfully invoked method: {}", method.getName());
        } catch (Exception e) {
            log.error("Error invoking method {}: {}", method.getName(), e.getMessage());
        }
    }

    /**
     * Record for scheduler status response.
     */
    public record DynamicSchedulerRecord(String schedulerName, boolean isActive) {
    }
}
