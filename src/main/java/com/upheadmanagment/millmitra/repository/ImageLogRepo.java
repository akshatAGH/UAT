/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ImageLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ImageLogRepo extends JpaRepository<ImageLog, Long> {
    String findFieldNameByModifyName(String fileName);

    ImageLog findByModifyName(String fileName);
}
