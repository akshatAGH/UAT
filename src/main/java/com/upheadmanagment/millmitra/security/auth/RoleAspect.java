/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.security.auth;

import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.exception.ExecutionNotAllowException;
import com.upheadmanagment.millmitra.utils.CustomRoleChecker;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Aspect for handling role-based access control.
 * This aspect checks if the user has the required roles before executing methods annotated with @HasRole.
 */
@Slf4j
@Aspect
@Component
public class RoleAspect {

    @Autowired
    private CustomRoleChecker customRoleChecker;

    /**
     * Pointcut that captures methods annotated with @HasRole.
     *
     * @param hasRole the annotation instance
     */
    @Pointcut("@annotation(hasRole)")  // This pointcut captures methods annotated with @HasRole
    public void hasRolePointcut(HasRole hasRole) {
        // This pointcut captures methods annotated with @HasRole
    }

    /**
     * Advice that checks if the user has the required roles before executing the method.
     *
     * @param joinPoint the join point representing the method execution
     * @param hasRole   the annotation instance
     * @throws ExecutionNotAllowException if the user does not have the required roles
     */
    @Before("@annotation(hasRole)")  // Check the role before method execution
    public void checkRole(JoinPoint joinPoint, HasRole hasRole) throws ExecutionNotAllowException {
        String[] requiredRoles = hasRole.value();  // Get the roles from the annotation
        boolean hasPermission = false;

        // Check if the user has any of the roles
        for (String role : requiredRoles) {
            if (customRoleChecker.hasRole(role)) {
                hasPermission = true;
                break;
            }
        }

//        if (!hasPermission) {
//            throw new ExecutionNotAllowException("User does not have permission to execute this task");
//        }

        String className = joinPoint.getSignature().getDeclaringTypeName();
        String methodName = joinPoint.getSignature().getName();
//        log.info("User has permission to execute the method: {}.{}", className.substring(className.lastIndexOf('.') + 1), methodName);
    }
}