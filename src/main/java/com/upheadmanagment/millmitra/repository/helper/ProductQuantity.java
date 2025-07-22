/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.helper;

import java.math.BigDecimal;

/**
 * ProductQuantity
 *
 * @author SUNIT MAL
 * @since 22-07-25
 */
public record ProductQuantity(
        Long productId,
        BigDecimal quantityPerQuintal,
        BigDecimal quantityPerBag
) {
}
