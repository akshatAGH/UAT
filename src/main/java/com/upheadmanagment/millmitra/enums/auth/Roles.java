/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums.auth;

public enum Roles {
    ADMIN,
    PURCHASE_HEAD,
    PURCHASE_EXECUTIVE,
    LAB_TECHNICIAN,
    UNLOAD_SUPERVISOR,
    SALE_HEAD,
    SALE_MANAGER, // SALE_EXECUTIVE
    DISPATCH_SUPERVISOR,
    STORE_KEEPER,
    STORE_HEAD,
    DEPT_HEAD,
    PRODUCTION_EXECUTIVE,
    PRODUCTION_STOCK_MANAGER,
    SECURITY_GUARD,
    TRANSPORT_SUPERVISOR;

    public static boolean isRoleContains(String role) {
        for (Roles r : Roles.values()) {
            if (r.name().equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }
}
