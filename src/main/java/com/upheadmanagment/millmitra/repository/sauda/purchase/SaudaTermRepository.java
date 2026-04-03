/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.purchase;

import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaTerm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SaudaTermRepository extends JpaRepository<SaudaTerm, Long> {

    Optional<SaudaTerm> findByBhaavResponseId(Long bhaavResponseId);

    List<SaudaTerm> findAllByBhaavResponseIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(Long bhaavResponseId);

    Optional<SaudaTerm> findFirstByBhaavResponseIdOrderByDeletedAscUpdatedAtDescIdDesc(Long bhaavResponseId);
}
