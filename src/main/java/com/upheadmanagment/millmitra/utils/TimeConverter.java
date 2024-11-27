/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.utils;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class TimeConverter {

    public static LocalDateTime getDateAndTimeInKolkataTimeZone(Instant dateAndTime) {
        return LocalDateTime.ofInstant(dateAndTime, java.time.ZoneId.of("Asia/Kolkata"));
    }

    public static String getDateAndTimeInKolkataTimeZone(Instant dateAndTime, String format) {
        LocalDateTime localDateTime = LocalDateTime.ofInstant(dateAndTime, java.time.ZoneId.of("Asia/Kolkata"));
        return localDateTime.format(DateTimeFormatter.ofPattern(format));
    }
}
