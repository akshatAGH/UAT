/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.file;

import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

/**
 * Utility class for file operations such as uploading, fetching, and generating URLs for files.
 * It handles image and document files, ensuring proper logging and error handling.
 */
@Slf4j
@Component
@ConditionalOnBean(FileUploadService.class)
public class FileHandelService {
    public static Set<String> ALLOWED_FILE_UPLOAD_EXTENSIONS = new HashSet<>(Arrays.asList("jpg", "jpeg", "png"));

    @Autowired
    private FileUploadService fileUploadService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Uploads multiple files to a specified directory and saves their logs in the database.
     *
     * @param files      The list of files to be uploaded.
     * @param dirName    The name of the main directory.
     * @param subDirName The name of the sub-directory.
     * @return A success message.
     * @throws AppException If an error occurs during the upload process.
     */
    @Transactional
    public String uploadMultipleFiles(List<MultipartFile> files, String dirName, String subDirName) throws AppException {
        String directoryKey = String.format("%s/%s/", dirName, subDirName);
        try {
            for (MultipartFile file : files) {
                if (file.isEmpty() || !ALLOWED_FILE_UPLOAD_EXTENSIONS.contains(FilenameUtils.getExtension(Objects.requireNonNull(file.getOriginalFilename())).toLowerCase())) {
                    continue;
                }
                fileUploadService.uploadImage(file, directoryKey);
            }
            return massagesUtil.languageProcess("file.success");
        } catch (Exception e) {
            log.error("Error occurred while uploading the file: {}", e.getMessage());
            throw new AppException(massagesUtil.languageProcess("file.upload.invalid"));
        }
    }
}
