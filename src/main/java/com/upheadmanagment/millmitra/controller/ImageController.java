/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controller;

import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.utils.ImageHandel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/img")
public class ImageController {
    @Autowired
    private ImageHandel imageHandel;

    @GetMapping("/get/{fileName}")
    public ResponseEntity<Object> getImage(@PathVariable String fileName) throws AppException {
        return imageHandel.getFile(fileName);
    }
}
