/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

@Configuration
public class AttendanceLoggingExecutorConfig {

    private static final AtomicInteger OVERFLOW_THREAD_COUNTER = new AtomicInteger(0);

    @Bean(name = "attendanceLoggingExecutor")
    public TaskExecutor attendanceLoggingExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("attendance-log-");
        executor.setRejectedExecutionHandler((r, exec) -> {
            ThreadFactory factory = runnable -> {
                Thread t = new Thread(runnable);
                t.setName("attendance-log-overflow-" + OVERFLOW_THREAD_COUNTER.incrementAndGet());
                t.setDaemon(false);
                return t;
            };
            factory.newThread(r).start();
        });
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.initialize();
        return executor;
    }
}
