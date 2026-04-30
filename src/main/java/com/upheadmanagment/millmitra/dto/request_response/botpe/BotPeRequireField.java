/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.botpe;

/**
 * Represents a single field descriptor sent inside the {@code requireField} array
 * in all outgoing BotPe API calls (Mill Mitra → BotPe).
 *
 * <p>The array is <strong>static</strong> per event type:
 * <ul>
 *   <li>Purchase Init / Nego : truck · quantiy · price</li>
 *   <li>Sales Init            : deliveryType · quantiy · price · region</li>
 *   <li>Sales Nego            : quantiy · price</li>
 * </ul>
 *
 * @param fieldName  logical field identifier recognised by BotPe
 * @param min        minimum accepted value (null = no lower bound)
 * @param max        maximum accepted value (null = no upper bound)
 * @param unit       unit string (e.g. "no", "mt", "bag", "rs", "enum")
 */
public record BotPeRequireField(String fieldName, Integer min, Integer max, String unit) {
}

