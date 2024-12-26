/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UnloadingReportDTO extends BaseDTO{
    private String juteQuality1;
    private String juteQuality2;
    private String juteQuality3;
    private String dankiDamage;
    private String plastic;
    private String reza;
    private String mixedBags;
    private String totalBags;
}
