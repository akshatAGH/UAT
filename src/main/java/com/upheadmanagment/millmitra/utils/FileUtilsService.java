/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.entity.ImageLog;
import com.upheadmanagment.millmitra.entity.OtherFileLog;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.setting.ImageLogRepo;
import com.upheadmanagment.millmitra.repository.setting.OtherFileLogRepo;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.*;

/**
 * Utility class for file operations such as uploading, fetching, and generating URLs for files.
 * It handles image and document files, ensuring proper logging and error handling.
 */
@Slf4j
@Component
public class FileUtilsService {
    public static Set<String> ALLOWED_FILE_UPLOAD_EXTENSIONS = new HashSet<>(Arrays.asList("jpg", "jpeg", "png"));

    @Value("${mill_mitra.image.upload-dir}")
    private String uploadDir;

    @Autowired
    private ImageLogRepo imageLogRepo;
    @Autowired
    private OtherFileLogRepo otherFileLogRepo;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Fetches the HTTP headers based on the file extension.
     *
     * @param jpgResource The UrlResource of the file.
     * @return The HttpHeaders containing the content type.
     * @throws AppException If an error occurs while fetching the headers.
     */
    private HttpHeaders getHttpHeaders(UrlResource jpgResource) throws AppException {
        if (jpgResource == null) {
            throw new AppException(massagesUtil.languageProcess("file.fetch.error"));
        }
        String extension = Objects.requireNonNull(jpgResource.getFilename()).substring(jpgResource.getFilename().lastIndexOf("."));
        HttpHeaders headers = new HttpHeaders();
        if (extension.equalsIgnoreCase(".png")) {
            headers.add(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_PNG_VALUE);
        } else if (extension.equalsIgnoreCase(".jpeg") || extension.equalsIgnoreCase(".jpg")) {
            headers.add(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_JPEG_VALUE);
        }
        return headers;
    }

    /**
     * Uploads a file to the server and saves its log in the database.
     *
     * @param file The file to be uploaded.
     * @return The URL of the uploaded file.
     * @throws AppException             If an error occurs during the upload process.
     * @throws InvalidArgumentException If the file is invalid.
     */
    @Transactional
    public String uploadFile(MultipartFile file) throws AppException, InvalidArgumentException {
        if (file.isEmpty() || !ALLOWED_FILE_UPLOAD_EXTENSIONS.contains(FilenameUtils.getExtension(Objects.requireNonNull(file.getOriginalFilename())).toLowerCase())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("file.upload.invalid", null));
        }
        try {
            String docDir = getFullPath(LocalDate.now());
            ImageLog uploadImageLog = imageLogRepo.save(ImageLog.builder().build());
            String newFileName = generateFileName(FilenameUtils.getExtension(file.getOriginalFilename()));
            File newFile = new File(docDir, newFileName);
            try (FileOutputStream fileOutputStream = new FileOutputStream(newFile.getAbsoluteFile())) {
                fileOutputStream.write(file.getBytes());
            }
            uploadImageLog.setImageName(newFileName);
            uploadImageLog.setModifyName(newFileName);
            uploadImageLog.setDirectory(docDir);
            imageLogRepo.save(uploadImageLog);
            return imageURLGenerator(newFileName);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("file.upload.failed", new Object[]{file.getOriginalFilename()}));
        }
    }

    /**
     * Creates a directory structure based on the current date and returns the full path.
     *
     * @param localDate The date to be used for creating the directory structure.
     * @return The full path of the created directory.
     * @throws AppException If an error occurs while creating the directory.
     */
    private String getFullPath(LocalDate localDate) throws AppException {
        String year = String.valueOf(localDate.getYear());
        String month = String.valueOf(localDate.getMonthValue());
        if (month.length() == 1) {
            month = "0" + month;
        }
        String fullPath = String.format("%s%s/%s", uploadDir, year, month);
        File directory = new File(fullPath);
        if (!directory.exists()) {
            boolean created = directory.mkdirs();
            if (!created) {
                throw new AppException("Failed to create directory: " + fullPath);
            }
        }
        return directory.getAbsolutePath();
    }

    /**
     * Fetches an image file based on the provided file name.
     *
     * @param fileName The name of the file to be fetched.
     * @return A ResponseEntity containing the file resource or an error message.
     * @throws AppException If an error occurs while fetching the file.
     */
    public ResponseEntity<Object> getFile(String fileName) throws AppException {
        try {
            String dir = imageLogRepo.findFieldNameByModifyName(fileName);
            String fullPath = String.format("%s/%s", dir, fileName);
            Path jpgPath = Paths.get(fullPath);
            UrlResource jpgResource = new UrlResource(jpgPath.toUri());
            if (jpgResource.exists() && jpgResource.isReadable()) {
                HttpHeaders headers = getHttpHeaders(jpgResource);
                return ResponseEntity.ok().headers(headers).body(jpgResource);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("Error occurred while fetching the file: ", e);
            throw new AppException(massagesUtil.languageProcess("file.fetch.error"));
        }
    }

    /**
     * Fetches a document file based on the provided file name.
     *
     * @param fileName The name of the file to be fetched.
     * @return A ResponseEntity containing the file resource or an error message.
     * @throws AppException If an error occurs while fetching the file.
     */
    public ResponseEntity<Object> getDocFile(String fileName) throws AppException {
        try {
            String dir = otherFileLogRepo.findFieldNameByModifyName(fileName);
            String fullPath = String.format("%s/%s", dir, fileName);
            Path jpgPath = Paths.get(fullPath);
            UrlResource jpgResource = new UrlResource(jpgPath.toUri());
            if (jpgResource.exists() && jpgResource.isReadable()) {
                HttpHeaders headers = getHttpHeaders(jpgResource);
                return ResponseEntity.ok().headers(headers).body(jpgResource);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("Error occurred while fetching the file: ", e);
            throw new AppException(massagesUtil.languageProcess("file.fetch.error"));
        }
    }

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
        List<File> savedFiles = new ArrayList<>();
        String fullPath = String.format("%s/%s/%s", uploadDir + File.separator + "Docs", dirName, subDirName);
        File directory = new File(fullPath);
        if (!directory.exists() && !directory.mkdirs()) {
            throw new AppException(massagesUtil.languageProcess("directory.create.error", null));
        }

        try {
            for (MultipartFile file : files) {
                if (file.isEmpty() || !ALLOWED_FILE_UPLOAD_EXTENSIONS.contains(FilenameUtils.getExtension(Objects.requireNonNull(file.getOriginalFilename())).toLowerCase())) {
                    continue;
                }
                String originalFileName = file.getOriginalFilename();
                if (originalFileName == null || originalFileName.isEmpty()) {
                    continue;
                }
                String newFileName = generateFileName(FilenameUtils.getExtension(originalFileName));
                File newFile = new File(fullPath, newFileName);

                // Write file to disk
                try (FileOutputStream fos = new FileOutputStream(newFile.getAbsoluteFile())) {
                    fos.write(file.getBytes());
                } catch (IOException ioe) {
                    log.error("Error occurred while uploading the file: ", ioe);
                    throw new AppException(massagesUtil.languageProcess("file.upload.failed", new Object[]{originalFileName}));
                }

                // Save file log in the database
                OtherFileLog fileLog = OtherFileLog.builder().fileName(originalFileName).modifyName(newFileName).directory(fullPath).parent(dirName).child(subDirName).build();
                otherFileLogRepo.save(fileLog);

                // Keep track of successfully saved files
                savedFiles.add(newFile);
            }
            return massagesUtil.languageProcess("file.success");
        } catch (Exception e) {
            // In case of any error, delete any files that were already saved
            for (File f : savedFiles) {
                if (f.exists()) {
                    if (f.delete())
                        log.info("Deleted file: {}", f.getAbsolutePath());
                    else
                        log.error("Failed to delete file: {}", f.getAbsolutePath());
                }
            }
            log.error("Error occurred while uploading the file: {}", e.getMessage());
            throw new AppException(massagesUtil.languageProcess("file.upload.invalid"));
        }
    }

    /**
     * Fetches all documents related to a specific saudaId.
     *
     * @param saudaId The ID of the sauda.
     * @return A ResponseEntity containing the list of documents.
     * @throws AppException If an error occurs while fetching the documents.
     */
    public ResponseEntity<Object> getDocsBySaudaId(String saudaId) throws AppException {
        try {
            // Fetch all logs related to the saudaId (assuming it is stored in `parent`)
            List<OtherFileLog> fileLogs = otherFileLogRepo.findByParent(saudaId);
            if (fileLogs.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No files found.");
            }

            log.info("Found {} files for saudaId {}", fileLogs.size(), saudaId);

            Map<String, Object> response = new HashMap<>();
            response.put("folderName", saudaId);

            log.info("Response: {}", response);

            // Group files by subFolder name
            Map<String, List<String>> subFolders = new HashMap<>();

            for (OtherFileLog fileLog : fileLogs) {
                String subFolder = fileLog.getChild();
                String fileUrl = ServletUriComponentsBuilder.fromCurrentContextPath().path("/img/doc-img/get/").path(fileLog.getModifyName()).toUriString();

                subFolders.computeIfAbsent(subFolder, k -> new ArrayList<>()).add(fileUrl);
            }

            log.info("Subfolders: {}", subFolders);

            // Convert to required structure
            List<Map<String, Object>> subFolderList = new ArrayList<>();
            for (Map.Entry<String, List<String>> entry : subFolders.entrySet()) {
                Map<String, Object> subFolderData = new HashMap<>();
                subFolderData.put("folderName", entry.getKey());
                subFolderData.put("images", entry.getValue());
                subFolderList.add(subFolderData);
            }

            log.info("Subfolders: {}", subFolderList);

            response.put("subFolder", subFolderList);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching documents for saudaId {}: {}", saudaId, e.getMessage());
            throw new AppException(massagesUtil.languageProcess("file.doc.fetch.error"));
        }
    }

    /**
     * Generates a unique file name using UUID and current timestamp.
     *
     * @param fileExtension The file extension to be used.
     * @return A unique file name.
     */
    private String generateFileName(String fileExtension) {
        String extension = String.format(".%s", fileExtension);
        String timestamp = String.valueOf(System.currentTimeMillis());
        return UUID.randomUUID() + "-" + timestamp + extension;
    }

    /**
     * Generates a URL for the uploaded image.
     *
     * @param fileName The name of the file.
     * @return The generated URL.
     */
    private String imageURLGenerator(String fileName) {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString() + "/img/get/" + fileName;
    }
}
