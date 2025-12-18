/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.helper;

import com.upheadmanagment.millmitra.dto.helper.Pagination;

/**
 * CustomResponseWithPage
 *
 * @author SUNIT MAL
 * @since 17-12-25
 */
public record CustomResponseWithPage<T, W>(
        T content, Pagination pagination, W extraData
) {
}
