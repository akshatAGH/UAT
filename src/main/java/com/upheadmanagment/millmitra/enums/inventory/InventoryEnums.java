/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums.inventory;

public class InventoryEnums {

    public enum StockType {
        BUY,
        USED
    }

    public enum ApprovalStatus {
        DRAFT,
        PENDING,
        SH_APPROVED,
        SH_REJECTED,
        DH_APPROVED,
        DH_REJECTED,
        APPROVED,
        DELIVERED,
        FULL_DELIVERED,
        PARTIAL_DELIVERED,
        CANCEL_DELIVERED,
    }

    public enum PurchaseOrderStatus {
        DRAFT,
        CONFIRMED,
        PARTIALLY_RECEIVED,
        RECEIVED,
        CANCELLED
    }

    public enum QuantityType {
        NONE, // No specific unit

        // Weight-Based Units
        KG,       // Kilogram
        G,        // Gram
        TON,      // Metric Ton (1000 kg)
        LB,       // Pound
        OZ,       // Ounce

        // Volume-Based Units
        LITRE,    // Liter
        ML,       // Milliliter
        GALLON,   // Gallon
        CUBIC_METER, // m³ - Cubic Meter

        // Length-Based Units
        FEET,     // Feet
        METER,    // Meter
        CM,       // Centimeter
        MM,       // Millimeter
        INCH,     // Inch

        // Count-Based Units
        PIECE,    // Single item count
        PACK,     // Pack of items
        BOX,      // Box of items
        CARTON,   // Carton
        ROLL,     // Roll of materials

        // Area-Based Units
        SHEET,    // For sheets of material
        SQUARE_METER, // m² - Square Meter
        SQUARE_FEET,  // ft² - Square Feet
        ACRE,         // For large land areas
        HECTARE,      // Land measurement

        // Time-Based Units
        HOUR,     // Work hours
        MINUTE,   // Work minutes
        DAY,      // Work days
        SHIFT,     // Factory shift

        // Other units
        SET,      // Set of items
        PAIR,       // Pair of items
        RIM,     // RIM - typically used for paper or similar products
        DISTA   // Distance measurement
    }

}
