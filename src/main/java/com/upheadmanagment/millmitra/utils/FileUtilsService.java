/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.entity.ImageLog;
import com.upheadmanagment.millmitra.entity.OtherFileLog;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.ImageLogRepo;
import com.upheadmanagment.millmitra.repository.OtherFileLogRepo;
import lombok.extern.slf4j.Slf4j;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.*;

@Slf4j
@Component
public class FileUtilsService {
    public static Set<String> ALLOWED_FILE_UPLOAD_EXTENSIONS = new HashSet<>(
            Arrays.asList("jpg", "jpeg", "png"));

    @Value("${mill_mitra.image.upload-dir}")
    private String uploadDir;

    @Autowired
    private ImageLogRepo imageLogRepo;
    @Autowired
    private OtherFileLogRepo otherFileLogRepo;


    public String uploadFile(MultipartFile file) throws AppException, InvalidArgumentException {
        if (file.isEmpty() || !ALLOWED_FILE_UPLOAD_EXTENSIONS.contains(getExtension(Objects.requireNonNull(file.getOriginalFilename())))) {
            throw new InvalidArgumentException("Please upload a valid image file.");
        }
        try {
            LocalDate localDate = LocalDate.now();
            String year = String.valueOf(localDate.getYear());
            String month = String.valueOf(localDate.getMonthValue());
            if (month.length() == 1) {
                month = "0" + month;
            }
            String fullPath = String.format("%s%s/%s", uploadDir, year, month);
            File directory = new File(fullPath);
            if (!directory.exists()) {
                directory.mkdirs();
            }
            ImageLog uploadImageLog = imageLogRepo.save(ImageLog.builder().build());
            String originalFileName = file.getOriginalFilename();
            String newFileName = generateFileName(originalFileName);
            File newFile = new File(fullPath + "/" + newFileName);
            FileOutputStream fileOutputStream = new FileOutputStream(newFile);
            fileOutputStream.write(file.getBytes());
            fileOutputStream.close();
            uploadImageLog.setImageName(originalFileName);
            uploadImageLog.setModifyName(newFileName);
            uploadImageLog.setDirectory(fullPath);
            imageLogRepo.save(uploadImageLog);
            return imageURLGenerator(newFileName);
        } catch (Exception e) {
            throw new AppException("Error occurred while uploading the file " + file.getOriginalFilename() + ". Please try again later.");
        }
    }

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
            throw new AppException("Error occurred while fetching the file: " + fileName);
        }
    }

    private static HttpHeaders getHttpHeaders(UrlResource jpgResource) throws AppException {
        if (jpgResource == null) {
            throw new AppException("Error occurred while fetching the file.");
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


    public String updateFile(String fileName, MultipartFile newFile) throws AppException, InvalidArgumentException {
        if (newFile.isEmpty() ||
                !(Objects.requireNonNull(newFile.getOriginalFilename()).toLowerCase().endsWith(".png") ||
                        newFile.getOriginalFilename().toLowerCase().endsWith(".jpg") ||
                        newFile.getOriginalFilename().toLowerCase().endsWith(".jpeg"))) {
            throw new InvalidArgumentException("Please upload a valid image file.");
        }
        try {
            // Fetch existing file information
            String dir = imageLogRepo.findFieldNameByModifyName(fileName);
            String fullPath = String.format("%s/%s", dir, fileName);
            Path FilePath = Paths.get(fullPath);

            // Delete the old file
            Files.deleteIfExists(FilePath);

            // Save the new file
            String extension = Objects.requireNonNull(newFile.getOriginalFilename()).substring(newFile.getOriginalFilename().lastIndexOf("."));
            File updatedFile = new File(fullPath);
            FileOutputStream fileOutputStream = new FileOutputStream(updatedFile);
            fileOutputStream.write(newFile.getBytes());
            fileOutputStream.close();

            // Update the log
            ImageLog uploadImageLog = imageLogRepo.findByModifyName(fileName);
            if (uploadImageLog != null) {
                uploadImageLog.setImageName(newFile.getOriginalFilename());
                imageLogRepo.save(uploadImageLog);
            }
            return fileName;
        } catch (Exception e) {
            log.error("Error occurred while updating the file: {}", e.getMessage());
            throw new AppException("Error occurred while updating the file: " + fileName);
        }
    }
//    public ResponseEntity<Object> deleteFile(String fileName) throws AppException {
//        try {
//            // Fetch existing file information
//            String dir = imageLogRepo.findFieldNameByModifyName(fileName);
//            String fullPath = String.format("%s/%s", dir, fileName);
//            Path filePath = Paths.get(fullPath);
//
//            // Delete the file
//            Files.deleteIfExists(filePath);
//
//            // Delete the log
//            ImageLog uploadImageLog = imageLogRepo.findByModifyName(fileName);
//            if (uploadImageLog != null) {
//                imageLogRepo.delete(uploadImageLog);
//            }
//
//            return ResponseEntity.ok("File deleted successfully");
//        } catch (Exception e) {
//            log.error("Error occurred while deleting the file: {}", e.getMessage());
//            throw new AppException("Error occurred while deleting the file: " + fileName);
//        }
//    }

    public String uploadMultipleFiles(List<MultipartFile> files,String dirName,String subDirName) throws AppException {
        try {
            String fullPath = String.format("%s/%s/%s", uploadDir+File.separator+"Docs", dirName, subDirName);
            File directory = new File(fullPath);
            if (!directory.exists()) {
                directory.mkdirs();
            }
            OtherFileLog otherFileLog = otherFileLogRepo.save(OtherFileLog.builder().build());
            for (MultipartFile file : files) {
                String originalFileName = file.getOriginalFilename();
                if (originalFileName == null || originalFileName.isEmpty()) {
                    continue;
                }
                String newFileName = generateFileName(originalFileName);
                File newFile = new File(fullPath + "/" + newFileName);
                FileOutputStream fileOutputStream = new FileOutputStream(newFile);
                fileOutputStream.write(file.getBytes());
                fileOutputStream.close();
                otherFileLog.setFileName(originalFileName);
                otherFileLog.setModifyName(newFileName);
                otherFileLog.setDirectory(fullPath);
                otherFileLog.setParent(dirName);
                otherFileLog.setChild(subDirName);
                otherFileLogRepo.save(otherFileLog);
            }
            return "Files uploaded successfully";
        } catch (Exception e) {
            log.error("Error occurred while uploading the file: {}", e.getMessage());
            throw new AppException("Error occurred while uploading the file. Please try again later.");
        }
    }
//    public String uploadMultiplePdfFiles(List<MultipartFile> files, String dirName, String subDirName) throws AppException {
//        try {
//            String fullPath = String.format("%s/%s/%s", uploadDir + File.separator + "Docs", dirName, subDirName);
//            File directory = new File(fullPath);
//            if (!directory.exists()) {
//                directory.mkdirs();
//            }
//
//            OtherFileLog otherFileLog = otherFileLogRepo.save(OtherFileLog.builder().build());
//
//            for (MultipartFile file : files) {
//                String originalFileName = file.getOriginalFilename();
//
//                if (originalFileName == null || originalFileName.isEmpty()) {
//                    continue;
//                }
//
//                // Validate PDF file type
//                if (!Objects.equals(file.getContentType(), "application/pdf")) {
//                    log.warn("Skipping non-PDF file: {}", originalFileName);
//                    continue;
//                }
//
//                String newFileName = generateFileName(originalFileName);
//                File newFile = new File(fullPath + File.separator + newFileName);
//
//                try (FileOutputStream fileOutputStream = new FileOutputStream(newFile)) {
//                    fileOutputStream.write(file.getBytes());
//                }
//
//                otherFileLog.setFileName(originalFileName);
//                otherFileLog.setModifyName(newFileName);
//                otherFileLog.setDirectory(fullPath);
//                otherFileLog.setParent(dirName);
//                otherFileLog.setChild(subDirName);
//                otherFileLogRepo.save(otherFileLog);
//            }
//
//            return "PDF files uploaded successfully";
//        } catch (Exception e) {
//            log.error("Error occurred while uploading the PDF file: {}", e.getMessage());
//            throw new AppException("Error occurred while uploading the PDF file. Please try again later.");
//        }
//    }

    public ResponseEntity<Object> getOtherFile(String dirName, String subDirName) throws AppException {
        try {
            List<OtherFileLog> fileLogs = otherFileLogRepo.findByParentAndChild(dirName, subDirName)
                    .orElseThrow(() -> new AppException("No files found in the directory"));

            if (fileLogs.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No files found in the specified directory.");
            }

            String fullPath = String.format("%s/%s/%s", uploadDir + File.separator + "Docs", dirName, subDirName);
            File directory = new File(fullPath);

            if (!directory.exists() || !directory.isDirectory()) {
                throw new AppException("Invalid directory path.");
            }

            List<String> fileUrls = new ArrayList<>();
            for (OtherFileLog fileLog : fileLogs) {
                fileUrls.add(ServletUriComponentsBuilder.fromCurrentContextPath()
                        .path("/file/get/docs/")
                        .path(dirName).path("/").path(subDirName).path("/")
                        .path(fileLog.getModifyName())
                        .toUriString());
            }
            return ResponseEntity.ok(fileUrls);

            // Option 2: Return Files as a ZIP (Uncomment below if you want zip instead of URLs)
        /*
        File zipFile = new File(fullPath + ".zip");
        try (ZipOutputStream zipOut = new ZipOutputStream(new FileOutputStream(zipFile))) {
            for (OtherFileLog fileLog : fileLogs) {
                File fileToZip = new File(fullPath + "/" + fileLog.getModifyName());
                if (fileToZip.exists()) {
                    try (FileInputStream fis = new FileInputStream(fileToZip)) {
                        ZipEntry zipEntry = new ZipEntry(fileToZip.getName());
                        zipOut.putNextEntry(zipEntry);
                        byte[] bytes = new byte[1024];
                        int length;
                        while ((length = fis.read(bytes)) >= 0) {
                            zipOut.write(bytes, 0, length);
                        }
                    }
                }
            }
        }

        Resource resource = new InputStreamResource(new FileInputStream(zipFile));
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + zipFile.getName() + "\"");
        return ResponseEntity.ok()
                .headers(headers)
                .contentLength(zipFile.length())
                .body(resource);
        */

        } catch (Exception e) {
            log.error("Error occurred while fetching the files: {}", e.getMessage());
            throw new AppException("Error occurred while fetching the files from: " + dirName + "/" + subDirName);
        }
    }

    private String generateFileName(String originalFileName) {
        String extension = originalFileName.substring(originalFileName.lastIndexOf("."));
        String timestamp = String.valueOf(System.currentTimeMillis());
        return UUID.randomUUID() + "-" + timestamp + extension;
    }

    private String imageURLGenerator(String fileName) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .build()
                .toUriString() + "/img/get/" + fileName;
    }

    public static String getExtension(String fileName) {
        String extension = "";
        if (fileName.contains(".")) {
            extension = fileName.substring(fileName.lastIndexOf(".") + 1);
        }
        return extension.toLowerCase();
    }
}
