/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Segmentation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;

@Repository
public interface SegmentationRepo extends JpaRepository<Segmentation,Long> {
    List<Segmentation> findAllByFavoriteAndPartyId(boolean favorite, boolean partyId);
    List<Segmentation> findAllByPartyId(boolean partyId);
    List<Segmentation> findAllByFavoriteAndBrokerId(boolean favorite, boolean brokerId);
    List<Segmentation> findAllByBrokerId(boolean brokerId);
}
