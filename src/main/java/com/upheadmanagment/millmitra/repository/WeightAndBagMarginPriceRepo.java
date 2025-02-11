/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.WeightAndBagMarginPrice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WeightAndBagMarginPriceRepo extends JpaRepository<WeightAndBagMarginPrice, Long> {
    List<WeightAndBagMarginPrice> findAllAndDeletedFalse();

    Optional<WeightAndBagMarginPrice> findByIdAndDeletedFalse(Long id);
}
