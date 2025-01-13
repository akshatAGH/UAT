/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.DirectDispatchInformation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.stream.Stream;

public interface DirectDispatchInformationRepo extends JpaRepository<DirectDispatchInformation, Long> {
    Optional<DirectDispatchInformation> findByProductSaudaResponseId(Long productSaudaResponseId);
}
