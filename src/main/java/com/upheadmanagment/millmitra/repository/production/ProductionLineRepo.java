/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductionLineRepo extends JpaRepository<ProductionLine, Long> {
    List<ProductionLine> findAllByMillIdIn(List<Long> mills);

    Optional<ProductionLine> findByIdAndDeletedFalse(Long id);

    List<ProductionLine> findAllByDeletedFalse();

    List<ProductionLine> findAllByMillIdInAndDeletedFalse(List<Long> mills);

    List<ProductionLine> findAllByMillIdAndDeletedFalse(Long millId);

    List<ProductionLine> findAllByMillIdInAndChakkiLineAndDeletedFalse(List<Long> millIds, boolean chakkiLine);

    List<ProductionLine> findAllByMillIdAndChakkiLineAndDeletedFalse(Long millId, boolean chakkiLine);

    int countAllByMillIdAndDeletedFalse(Long millId);

    Optional<ProductionLine> findByProductionLineNameIgnoreCaseAndMillId(String productionLineName, Long millId);
}
