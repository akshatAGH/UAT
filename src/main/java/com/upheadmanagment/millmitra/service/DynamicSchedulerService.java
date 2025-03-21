/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.annotation.DynamicScheduler;
import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
import com.upheadmanagment.millmitra.repository.SchedulerPropertiesRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class DynamicSchedulerService {
    @Autowired
    private ApplicationContext applicationContext;

    @Value("${mill-mitra.scheduler.report-sending.enable}")
    private boolean reportSendingEnable;
    @Value("${mill-mitra.scheduler.production-insert-notification.enable}")
    private boolean productionInsertNotificationEnable;
    @Value("${mill-mitra.scheduler.shift-end-notification.enable}")
    private boolean shiftEndNotificationEnable;
    @Autowired
    private SchedulerPropertiesRepo schedulerPropertiesRepo;

    public List<DynamicSchedulerRecord> getAllSchedulerStatus() {
        return List.of(
                new DynamicSchedulerRecord(SchedulerPropertyEnum.REPORT_SENDING_CRON.name(), reportSendingEnable),
                new DynamicSchedulerRecord(SchedulerPropertyEnum.PRODUCTION_INSERT_NOTIFICATION_CRON.name(), productionInsertNotificationEnable),
                new DynamicSchedulerRecord(SchedulerPropertyEnum.SHIFT_END_NOTIFICATION_CRON.name(), shiftEndNotificationEnable)
        );
    }

    public void updateSchedulerStatus(SchedulerPropertyEnum schedulerPropertyEnum, boolean isActive) {
        switch (schedulerPropertyEnum) {
            case REPORT_SENDING_CRON -> {
                reportSendingEnable = isActive;
                System.setProperty("mill-mitra.scheduler.report-sending.enable", String.valueOf(isActive));
            }
            case PRODUCTION_INSERT_NOTIFICATION_CRON -> {
                productionInsertNotificationEnable = isActive;
                System.setProperty("mill-mitra.scheduler.production-insert-notification.enable", String.valueOf(isActive));
            }
            case SHIFT_END_NOTIFICATION_CRON -> {
                shiftEndNotificationEnable = isActive;
                System.setProperty("mill-mitra.scheduler.shift-end-notification.enable", String.valueOf(isActive));
            }
            default -> throw new IllegalArgumentException("Invalid Scheduler Property");
        }
    }

    public void executeDynamicSchedulers() {
        Map<String, Object> beans = applicationContext.getBeansWithAnnotation(Component.class);

        for (Object bean : beans.values()) {
            Method[] methods = bean.getClass().getDeclaredMethods();
            for (Method method : methods) {
                if (method.isAnnotationPresent(DynamicScheduler.class)) {
                    DynamicScheduler annotation = method.getAnnotation(DynamicScheduler.class);

                    SchedulerPropertyEnum[] values = annotation.value();
                    if (Arrays.asList(values).contains(SchedulerPropertyEnum.NONE)) {
                        String cronExpression = schedulerPropertiesRepo.findCronExpressionByProperty(SchedulerPropertyEnum.NONE);
                        log.info("Cron Expression: {}", cronExpression);
//                        invokeMethod(bean, method, "0/10 * * * * *");
                    }
                }
            }
        }
    }

    private void invokeMethod(Object bean, Method method, String cron) {
        try {
            method.setAccessible(true);
            if (method.getParameterCount() == 1 && method.getParameterTypes()[0] == String.class) {
                method.invoke(bean, cron);
//                System.setProperty("scheduler.cron", cron);
                log.info("Successfully invoked method: {}", method.getName());
            } else {
                log.warn("Method {} cannot be invoked due to incorrect parameters.", method.getName());
            }
        } catch (Exception e) {
            log.error("Error invoking method {}: {}", method.getName(), e.getMessage());
        }
    }

    private record DynamicSchedulerRecord(
            String schedulerName,
            boolean isActive
    ) {
    }
}

