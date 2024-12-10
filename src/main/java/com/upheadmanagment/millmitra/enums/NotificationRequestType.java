/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.enums;

public enum NotificationRequestType {
    BROADCAST, INDIVIDUAL;

    public static boolean isTypeExist(String type) {
        for (NotificationRequestType notificationRequestType : NotificationRequestType.values()) {
            if (notificationRequestType.name().equals(type)) {
                return true;
            }
        }
        return false;
    }
}
