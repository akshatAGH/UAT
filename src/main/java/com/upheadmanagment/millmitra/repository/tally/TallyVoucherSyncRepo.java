/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.tally;

import com.upheadmanagment.millmitra.entity.tally.TallyVoucherSync;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for TallyVoucherSync entity.
 *
 * @author SUNIT MAL
 * @since 24-02-26
 */
@Repository
public interface TallyVoucherSyncRepo extends JpaRepository<TallyVoucherSync, Long> {
}

