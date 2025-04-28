package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.Claims;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TallyPurchaseVoucher {
    @NotBlank(message = "Party Name is required")
    private String partyName;
    @NotBlank(message = "Party State is required")
    private String partyState;
    @NotBlank(message = "Reference is required")
    private String reference;
    private double rate;
    private double quantity;
    @Pattern(regexp = "^(GROSS|NET)$", message = "Only 'GROSS' or 'NET' are allowed")
    private String grossWeightOrNetWeight;
    private double discount;
    private double soudaRetention;
    private double unloadingCharges;
    private LocalDate date;
    @NotBlank(message = "Broker Code is required")
    private String brokerCode;
    @NotBlank(message = "Truck Number is required")
    private String truckNumber;
    @NotEmpty(message = "Claims cannot be empty")
    private List<Claims> claims;
    @JsonProperty("godown-location")
    @NotBlank(message = "Godown Location is required")
    private String godownLocation;
}