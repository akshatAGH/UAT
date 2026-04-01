/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.prices;

import com.upheadmanagment.millmitra.entity.prices.PriceChartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PriceChartItemRepo extends JpaRepository<PriceChartItem, Long> {

    List<PriceChartItem> findAllByPriceChartIdAndDeletedFalse(Long priceChartId);

    List<PriceChartItem> findAllByPriceChartBrandedIdAndDeletedFalse(Long priceChartBrandedId);

    Optional<PriceChartItem> findByIdAndDeletedFalse(Long id);

    List<PriceChartItem> findAllByDeletedFalse();

    List<PriceChartItem> findAllByExMillPriceIdAndDeletedFalse(Long exMillPriceId);

    List<PriceChartItem> findAllByProductBagMappingIdAndDeletedFalse(Long productBagMappingId);
}

