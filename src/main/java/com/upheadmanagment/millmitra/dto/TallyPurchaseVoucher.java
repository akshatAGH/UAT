/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.annotation.RequireField;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;
import java.util.List;

public class TallyPurchaseVoucher {
    @RequireField(message = "Party Name is required")
    private String partyName;
    @RequireField(message = "Party State is required")
    private String partyState;
    @RequireField(message = "Reference is required")
    private String reference;
    private double rate;
    private double quantity;
    @Pattern(regexp = "^(GROSS|NET)$", message = "Only 'GROSS' or 'NET' are allowed")
    private String grossWeightOrNetWeight;
    private double discount;
    private double soudaRetention;
    private double unloadingCharges;
    private LocalDate date;
    @RequireField(message = "Broker Code is required")
    private String brokerCode;
    @RequireField(message = "Truck Number is required")
    private String truckNumber;
    @RequireField(message = "Claims cannot be empty")
    private List<Claims> claims;
    @JsonProperty("godown-location")
    @RequireField(message = "Godown Location is required")
    private String godownLocation;
}
