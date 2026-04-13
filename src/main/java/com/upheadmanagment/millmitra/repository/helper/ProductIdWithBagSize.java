/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.helper;

public record ProductIdWithBagSize(
        Long id,
        Double bagSize
) {
    public ProductIdWithBagSize(Long id, Double bagSize) {
        this.id = id;
        this.bagSize = bagSize;
    }
}
