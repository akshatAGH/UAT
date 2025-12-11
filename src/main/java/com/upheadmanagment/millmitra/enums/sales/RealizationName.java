/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums.sales;

/**
 * RealizationName
 *
 * @author SUNIT MAL
 * @since 11-12-25
 */
public enum RealizationName {
    REALIZATION_FROM_TRADING,
    REALIZATION_FROM_BARDANA,
    REALIZATION_FROM_MOISTURE_GAIN
}
/*
REALIZATION_FROM_TRADING = Total realization obtained from ExMill Price REALIZATION consider one logic in
ex mill are collect those are present in the price chart.

REALIZATION_FROM_BARDANA = Manual entry by user based on actual bardana sold.

REALIZATION_FROM_MOISTURE_GAIN = manual entry by user then it calculated from wheat price.
 */