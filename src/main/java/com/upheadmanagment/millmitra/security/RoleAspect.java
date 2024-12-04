/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.security;

import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.exception.ExecutionNotAllowException;
import com.upheadmanagment.millmitra.utils.CustomRoleChecker;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class RoleAspect {

    @Autowired
    private CustomRoleChecker customRoleChecker;

    @Pointcut("@annotation(hasRole)")
    public void hasRolePointcut(HasRole hasRole) {
        // This pointcut captures methods annotated with @HasRole
    }

    // Before advice to check the role before the method executes
    @Before("@annotation(hasRole)")
    public void checkRole(HasRole hasRole) throws ExecutionNotAllowException {
        String requiredRole = hasRole.value();
        if (!customRoleChecker.hasRole(requiredRole)) {
            throw new ExecutionNotAllowException("User does not have permission to execute this task");
        }
    }
}