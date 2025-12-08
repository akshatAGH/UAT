/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.tally;


import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TemporaryLeaderDTO extends BaseDTO {
    private String name;

    private String parent;
    private String gstNo;
    private String panNumber;
    private String state;
    private String pincode;
    private String address;
}
