/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.utils.FileUtilsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/")
@Tag(name = "Image APIs")
public class ImageController {
    @Autowired
    private FileUtilsService fileUtilsService;

    @GetMapping("img/get/{fileName}")
    public ResponseEntity<Object> getImage(@PathVariable String fileName) throws AppException {
        return fileUtilsService.getFile(fileName);
    }

    @GetMapping("api/v1/mill-mitra/img/get/docs/{fileName}")
    // TODO:
    // Change the method
    // to fetch all image user saudaId in json format https://pastecode.io/s/rt49r3rk
    public ResponseEntity<Object> getDocs(@PathVariable String fileName) throws AppException {
        String[] dirNameAndSubDirName = fileName.split("/");
        String dirName = dirNameAndSubDirName[0];
        String subDirName = dirNameAndSubDirName[1];
        return fileUtilsService.getOtherFile(dirName, subDirName);
    }

    @PostMapping("img/upload")
    public ResponseEntity<Object> uploadImage(@RequestBody MultipartFile file) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Image uploaded successfully");
        response.setData(Map.of(
                "fileName", fileUtilsService.uploadFile(file)
        ));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("api/v1/mill-mitra/img/upload/docs")
    public ResponseEntity<Object> uploadDocs(@RequestBody List<MultipartFile> file, @RequestParam String dirName, @RequestParam String subDirName) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Document uploaded successfully");
        response.setData(Map.of(
                "fileName", fileUtilsService.uploadMultipleFiles(file, dirName, subDirName)
        ));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
