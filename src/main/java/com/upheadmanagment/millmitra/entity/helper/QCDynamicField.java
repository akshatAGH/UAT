package com.upheadmanagment.millmitra.entity.helper;

import com.upheadmanagment.millmitra.enums.purchase.form.FormSuffix;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * QCDynamicField
 *
 * @author SUNIT MAL
 * @since 15-04-26
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class QCDynamicField {
    private FormSuffix suffix;
    private BigDecimal value;
}
