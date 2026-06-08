/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.setting;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.service.file.FileHandelService;
import com.upheadmanagment.millmitra.service.file.FileUploadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/")
public class ImageController {
    @Autowired
    private FileHandelService fileHandelService;
    @Autowired
    private FileUploadService fileUploadService;

    /**
     * Retrieves documents associated with a specific sauda ID.
     *
     * @param saudaId the ID of the sauda for which documents are to be retrieved
     * @return ResponseEntity containing the documents associated with the sauda ID
     * @implNote This endpoint retrieves documents based on the provided sauda ID.
     * @apiNote {@code GET /api/v1/mill-mitra/img/get/docs/{saudaId}}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping(BaseController.BASE_URL_EXCEPT_TRAIL + "/img/get/docs")
    public ResponseEntity<Object> getDocsBySaudaId(@RequestParam String saudaId) {
        return new ResponseEntity<>(fileUploadService.getDocs(saudaId), HttpStatus.OK);
    }

    /**
     * Uploads an image file.
     *
     * @param file the image file to be uploaded
     * @return ResponseEntity containing the status and message of the upload operation
     * @implNote This endpoint allows the upload of an image file.
     * @apiNote {@code POST /img/upload}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PostMapping(
            path = {
                    "/api/v1/mill-mitra/img/upload",
                    "/api/v2/mill-mitra/img/upload",
                    "/img/upload"
            }
    ) // TODO : ADMIN USE
    public ResponseEntity<Object> uploadImage(@RequestBody MultipartFile file) throws IOException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Image uploaded successfully");
        response.setData(Map.of(
                "fileName", fileUploadService.uploadImageUsingClint(file).getPublicUrl()
        ));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Uploads an image file.
     *
     * @param file the image file to be uploaded
     * @return ResponseEntity containing the status and message of the upload operation
     * @implNote This endpoint allows the upload of an image file.
     * @apiNote {@code POST /img/upload}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PostMapping("/img/upload") // TODO : BROKER APP USE
    public ResponseEntity<Object> uploadBrokerImage(@RequestBody MultipartFile file) throws IOException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Image uploaded successfully");
        response.setData(Map.of(
                "fileName", fileUploadService.uploadImageUsingClint(file).getPublicUrl()
        ));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Uploads multiple document files.
     *
     * @param file       the list of document files to be uploaded
     * @param dirName    the directory name where the files will be uploaded
     * @param subDirName the sub-directory name where the files will be uploaded
     * @return ResponseEntity containing the status and message of the upload operation
     * @throws AppException if an application-specific error occurs
     * @implNote This endpoint allows the upload of multiple document files.
     * @apiNote {@code POST /api/v1/mill-mitra/img/upload/docs}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PostMapping(BaseController.BASE_URL_EXCEPT_TRAIL + "/img/upload/docs")
    public ResponseEntity<Object> uploadDocs(@RequestBody List<MultipartFile> file, @RequestParam String dirName, @RequestParam String subDirName) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Document uploaded successfully");
        response.setData(Map.of(
                "fileName", fileHandelService.uploadMultipleFiles(file, dirName, subDirName)
        ));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @DeleteMapping(BaseController.BASE_URL_EXCEPT_TRAIL + "/img/delete")  // TODO : ADMIN USE
    public ResponseEntity<Object> deleteFile(@RequestParam String fileName) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("File deleted successfully");
        fileUploadService.deleteFile(fileName);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}

