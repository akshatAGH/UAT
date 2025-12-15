/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.settings.RequisitionIdParameter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RequisitionIdParameterRepo extends JpaRepository<RequisitionIdParameter, Long> {
}
