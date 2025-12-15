/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.setting;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.utils.FileUtilsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/")
public class ImageController {
    @Autowired
    private FileUtilsService fileUtilsService;

    /**
     * Retrieves an image by its file name.
     *
     * @param fileName the name of the image file to retrieve
     * @return ResponseEntity containing the image file
     * @implNote This endpoint retrieves an image file based on the provided file name.
     * @apiNote {@code GET /img/get/{fileName}}
     * @author SUNIT MAL
     * @since 24-10-23
     * @throws AppException if there is an error retrieving the file
     */
    @GetMapping("img/get/{fileName}")
    public ResponseEntity<Object> getImage(@PathVariable String fileName) throws AppException {
        return fileUtilsService.getFile(fileName);
    }

    /**
     * Retrieves a document image by its file name.
     *
     * @param fileName the name of the document image file to retrieve
     * @return ResponseEntity containing the document image file
     * @implNote This endpoint retrieves a document image file based on the provided file name.
     * @apiNote {@code GET /img/doc-img/get/{fileName}}
     * @author SUNIT MAL
     * @since 24-10-23
     * @throws AppException if there is an error retrieving the file
     */
    @GetMapping("img/doc-img/get/{fileName}")
    public ResponseEntity<Object> getDocsImage(@PathVariable String fileName) throws AppException {
        return fileUtilsService.getDocFile(fileName);
    }

    /**
     * Retrieves documents associated with a specific sauda ID.
     *
     * @param saudaId the ID of the sauda for which documents are to be retrieved
     * @return ResponseEntity containing the documents associated with the sauda ID
     * @implNote This endpoint retrieves documents based on the provided sauda ID.
     * @apiNote {@code GET /api/v1/mill-mitra/img/get/docs/{saudaId}}
     * @author SUNIT MAL
     * @since 24-10-23
     * @throws AppException if there is an error retrieving the documents
     */
    @GetMapping("api/v1/mill-mitra/img/get/docs/{saudaId}")
    public ResponseEntity<Object> getDocsBySaudaId(@PathVariable String saudaId) throws AppException {
        return fileUtilsService.getDocsBySaudaId(saudaId);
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
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException              if an application-specific error occurs
     */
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

    /**
     * Uploads multiple document files.
     *
     * @param file       the list of document files to be uploaded
     * @param dirName    the directory name where the files will be uploaded
     * @param subDirName the sub-directory name where the files will be uploaded
     * @return ResponseEntity containing the status and message of the upload operation
     * @implNote This endpoint allows the upload of multiple document files.
     * @apiNote {@code POST /api/v1/mill-mitra/img/upload/docs}
     * @author SUNIT MAL
     * @since 24-10-23
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException              if an application-specific error occurs
     */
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
