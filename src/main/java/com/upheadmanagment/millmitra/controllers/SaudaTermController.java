package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.enums.SaudaTerm;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/mill-mitra/SaudaTerms")
@Tag(name = "SaudaTerms API")
public class SaudaTermController {

        @GetMapping("/getSaudaTerms")
        public Map<String, Object> getAllSaudaTerms() {
            return Map.of(
                    "PaymentTerm", getPaymentTerms(),
                    "Weightment", getWeightmentTerms(),
                    "FinalWeightment", getFinalWeightmentTerms(),
                    "Packing", getPackingTerms(),
                    "Freight", getFreightTerms()
            );
        }

        // Helper method to get PaymentTerm with descriptions
        private Map<String, String> getPaymentTerms() {
            return Arrays.stream(SaudaTerm.PaymentTerm.values())
                    .collect(Collectors.toMap(Enum::name, SaudaTerm.PaymentTerm::getDescription));
        }

        // Helper method to get Weightment terms
        private String[] getWeightmentTerms() {
            return Arrays.stream(SaudaTerm.Weightment.values())
                    .map(Enum::name)
                    .toArray(String[]::new);
        }

        // Helper method to get FinalWeightment terms
        private String[] getFinalWeightmentTerms() {
            return Arrays.stream(SaudaTerm.FinalWeightment.values())
                    .map(Enum::name)
                    .toArray(String[]::new);
        }

        // Helper method to get Packing terms
        private String[] getPackingTerms() {
            return Arrays.stream(SaudaTerm.Packing.values())
                    .map(Enum::name)
                    .toArray(String[]::new);
        }

        // Helper method to get Freight terms
        private String[] getFreightTerms() {
            return Arrays.stream(SaudaTerm.Freight.values())
                    .map(Enum::name)
                    .toArray(String[]::new);
        }


}
