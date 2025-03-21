/// *
// * Copyright (c) Uphead Management 2024.  All rights reserved.
// * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
// * including photocopying, recording, or other electronic or mechanical methods.
// */
//
//package com.upheadmanagment.millmitra.security;
//
//import com.upheadmanagment.millmitra.annotation.DynamicScheduler;
//import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
//import lombok.extern.slf4j.Slf4j;
//import org.aspectj.lang.JoinPoint;
//import org.aspectj.lang.annotation.Aspect;
//import org.aspectj.lang.annotation.Before;
//import org.aspectj.lang.annotation.Pointcut;
//import org.springframework.stereotype.Component;
//
//@Slf4j
//@Aspect
//@Component
//public class DynamicSchedulerAspect {
//
//    @Pointcut("@annotation(dynamicScheduler)")
//    public void dynamicSchedulerPointcut(DynamicScheduler dynamicScheduler) {
//        // Pointcut for methods annotated with @DynamicScheduler
//        // This method is empty because the annotation itself is the pointcut
//    }
//
//    @Before("@annotation(dynamicScheduler)")
//    public void checkDynamicSchedulerPoint(JoinPoint joinPoint, DynamicScheduler dynamicScheduler) {
//        SchedulerPropertyEnum[] pointCutCapture = dynamicScheduler.value();
//
//        String className = joinPoint.getSignature().getDeclaringTypeName();
//        String methodName = joinPoint.getSignature().getName();
//        log.info(className + "." + methodName + "()");
//    }
//}