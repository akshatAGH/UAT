/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.tally;

import com.upheadmanagment.millmitra.entity.tally.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CollectionRepo extends JpaRepository<Collection, Long> {

    Optional<Collection> findByIdAndDeletedFalse(Long id);

    List<Collection> findAllByDeletedFalse();

    List<Collection> findAllByCollectionDateBetweenAndDeletedFalse(LocalDate fromDate, LocalDate toDate);
}