/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.file;

import com.upheadmanagment.millmitra.dto.request_response.file.CompressedUploadResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.Frame;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.HttpURLConnection;
import java.time.Duration;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * FileUploadUtils
 *
 * @author SUNIT MAL
 * @since 21-07-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "blob.space", name = "access-key")
public class FileUploadService {

    private static final int MAX_IMAGE_SIZE = 20 * 1024 * 1024; // 20 MB
    private static final int MAX_PDF_SIZE = 50 * 1024 * 1024; // 50 MB
    private static final int MAX_VIDEO_SIZE = 200 * 1024 * 1024; // 200 MB

    private final S3Presigner s3Presigner;
    private final S3Client s3Client;
    @Value("${blob.space.bucket-name}")
    private String bucketName;
    @Value("${blob.space.region}")
    private String region;


    /**
     * Compresses an image file and uploads it to a DigitalOcean Space.
     *
     * @param file the image file to be compressed and uploaded
     * @return CompressedUploadResponse containing the original filename, public URL of the uploaded file, and compressed size
     * @throws IOException if an error occurs during file processing or upload
     * @implNote This method reads an image file, compresses it to ensure the size is under 200 KB, and uploads it to a DigitalOcean Space.
     * @author SUNIT MAL
     * @since 21-07-25
     */
    public CompressedUploadResponse uploadImage(MultipartFile file, String location) throws IOException {
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException("File size exceeds the maximum limit of " + MAX_IMAGE_SIZE + " bytes");
        }
        byte[] dataToUpload;
        String contentType;

        if (file.getSize() <= 200_000) {
            // ✅ Small file → no compression
            dataToUpload = file.getBytes();
            contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
            log.info("Skipping compression, original size={} bytes", file.getSize());
        } else {
            // 🔧 Large file → compress
            log.info("Compressing file, original size={} bytes", file.getSize());
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

            BufferedImage image = ImageIO.read(file.getInputStream());
            if (image == null) {
                throw new IllegalArgumentException("Unsupported file type: " + file.getOriginalFilename());
            }

            // Convert to RGB
            BufferedImage rgbImage = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgbImage.createGraphics();
            try {
                g.drawImage(image, 0, 0, null);
            } finally {
                g.dispose();
            }

            // Compress loop
            float quality = 1.0f;
            do {
                outputStream.reset();
                ImageWriter jpgWriter = ImageIO.getImageWritersByFormatName("jpg").next();
                ImageWriteParam jpgWriteParam = jpgWriter.getDefaultWriteParam();
                jpgWriteParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                jpgWriteParam.setCompressionQuality(quality);

                try (ImageOutputStream ios = ImageIO.createImageOutputStream(outputStream)) {
                    jpgWriter.setOutput(ios);
                    jpgWriter.write(null, new IIOImage(rgbImage, null, null), jpgWriteParam);
                }
                jpgWriter.dispose();
                quality -= 0.05f;
            } while (outputStream.size() > 200_000 && quality > 0.1f);

            dataToUpload = outputStream.toByteArray();
            contentType = "image/jpeg";
            log.info("Compressed size={} bytes", dataToUpload.length);
        }

        String key = "docs/" + location + generateFileName(file.getOriginalFilename());

        // Presign PUT
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType)
                .acl("public-read")
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .putObjectRequest(putRequest)
                .signatureDuration(Duration.ofMinutes(5))
                .build();

        PresignedPutObjectRequest presigned = s3Presigner.presignPutObject(presignRequest);

        // HTTP PUT
        HttpURLConnection connection = (HttpURLConnection) presigned.url().openConnection();
        connection.setDoOutput(true);
        connection.setRequestMethod("PUT");

        // Add signed headers
        presigned.signedHeaders().forEach((headerName, values) -> {
            if (!values.isEmpty()) {
                connection.setRequestProperty(headerName, values.get(0));
            }
        });

        // Avoid chunked transfer
        connection.setFixedLengthStreamingMode(dataToUpload.length);

        try (OutputStream connOut = connection.getOutputStream()) {
            connOut.write(dataToUpload);
        }

        int responseCode = connection.getResponseCode();

        if (responseCode != HttpURLConnection.HTTP_OK && responseCode != HttpURLConnection.HTTP_NO_CONTENT) {
            log.error("Upload response: {} {} {}", responseCode, connection.getErrorStream(), connection.getResponseMessage());
            throw new RuntimeException("Upload failed with HTTP code: " + responseCode);
        }

        String publicUrl = String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName, region, key);
        return new CompressedUploadResponse(file.getOriginalFilename(), publicUrl, dataToUpload.length);
    }

    public CompressedUploadResponse uploadImageUsingClint(MultipartFile file) throws IOException {
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException("File size exceeds the maximum limit of " + MAX_IMAGE_SIZE + " bytes");
        }

        byte[] dataToUpload;
        String contentType;

        if (file.getSize() <= 200_000) {
            // ✅ Small file → no compression
            dataToUpload = file.getBytes();
            contentType = file.getContentType() != null ? file.getContentType() : "application/jpeg";
            log.info("Skipping compression, original size={} bytes for upload Image", file.getSize());
        } else {
            // 🔧 Large file → compress
            log.info("Compressing file, original size={} bytes  for upload Image", file.getSize());
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

            BufferedImage image = ImageIO.read(file.getInputStream());
            if (image == null) {
                throw new IllegalArgumentException("Unsupported file type: " + file.getOriginalFilename());
            }

            // Convert to RGB
            BufferedImage rgbImage = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgbImage.createGraphics();
            try {
                g.drawImage(image, 0, 0, null);
            } finally {
                g.dispose();
            }

            // Compress loop
            float quality = 1.0f;
            do {
                outputStream.reset();
                ImageWriter jpgWriter = ImageIO.getImageWritersByFormatName("jpg").next();
                ImageWriteParam jpgWriteParam = jpgWriter.getDefaultWriteParam();
                jpgWriteParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                jpgWriteParam.setCompressionQuality(quality);

                try (ImageOutputStream ios = ImageIO.createImageOutputStream(outputStream)) {
                    jpgWriter.setOutput(ios);
                    jpgWriter.write(null, new IIOImage(rgbImage, null, null), jpgWriteParam);
                }
                jpgWriter.dispose();
                quality -= 0.05f;
            } while (outputStream.size() > 200_000 && quality > 0.1f);

            dataToUpload = outputStream.toByteArray();
            contentType = "image/jpeg";
            log.info("Compressed size={} bytes  for upload Image", dataToUpload.length);
        }

        String key = "compressed/" + generateFileName(file.getOriginalFilename());

        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType)
                .acl("public-read")
                .build();

        s3Client.putObject(putRequest, RequestBody.fromBytes(file.getBytes()));

        String publicUrl = String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName, region, key);
        return new CompressedUploadResponse(file.getOriginalFilename(), publicUrl, file.getSize());
    }

    /**
     * uploads pdf file to a DigitalOcean Space.
     *
     * @param file the pdf file to be uploaded
     * @return upload response containing the original filename, public URL of the uploaded file, and size
     * @implNote This method handles large PDF files by uploading them in chunks to avoid memory issues.
     * @author SUNIT MAL
     * @since 21-07-25
     */
    public CompressedUploadResponse uploadPDF(MultipartFile file) {
        if (file.getSize() > MAX_PDF_SIZE) {
            throw new IllegalArgumentException("File size exceeds the maximum limit of " + MAX_PDF_SIZE + " bytes");
        }
        String key = "pdf/" + UUID.randomUUID() + "-" + Objects.requireNonNull(file.getOriginalFilename()).strip().replaceAll("\\s+", "-");

        // Step 1: Initiate multipart upload
        CreateMultipartUploadRequest createRequest = CreateMultipartUploadRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType("application/pdf")
                .acl(ObjectCannedACL.PUBLIC_READ)
                .build();

        CreateMultipartUploadResponse createResponse = s3Client.createMultipartUpload(createRequest);
        String uploadId = createResponse.uploadId();
        log.info("Started multipart upload, uploadId={}", uploadId);

        List<CompletedPart> completedParts = new ArrayList<>();
        long partSize = 5 * 1024 * 1024; // 5 MB
        byte[] buffer = new byte[(int) partSize];

        try (InputStream input = file.getInputStream()) {
            int partNumber = 1;
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                UploadPartRequest uploadPartRequest = UploadPartRequest.builder()
                        .bucket(bucketName)
                        .key(key)
                        .uploadId(uploadId)
                        .partNumber(partNumber)
                        .contentLength((long) bytesRead)
                        .build();

                UploadPartResponse uploadPartResponse = s3Client.uploadPart(uploadPartRequest,
                        RequestBody.fromBytes(copyOf(buffer, bytesRead)));

                log.info("Uploaded part {}, ETag={}", partNumber, uploadPartResponse.eTag());

                completedParts.add(CompletedPart.builder()
                        .partNumber(partNumber)
                        .eTag(uploadPartResponse.eTag())
                        .build());

                partNumber++;
            }

            // Step 2: Complete multipart upload
            CompletedMultipartUpload completedUpload = CompletedMultipartUpload.builder()
                    .parts(completedParts)
                    .build();

            CompleteMultipartUploadRequest completeRequest = CompleteMultipartUploadRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .uploadId(uploadId)
                    .multipartUpload(completedUpload)
                    .build();

            s3Client.completeMultipartUpload(completeRequest);
            log.info("Multipart upload completed for key={}", key);

        } catch (Exception ex) {
            log.error("Upload failed, aborting multipart upload", ex);
            AbortMultipartUploadRequest abortRequest = AbortMultipartUploadRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .uploadId(uploadId)
                    .build();
            s3Client.abortMultipartUpload(abortRequest);
            throw new RuntimeException("Failed to upload file in parts", ex);
        }

        String publicUrl = String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName, region, key);
        return new CompressedUploadResponse(file.getOriginalFilename(), publicUrl, file.getSize());
    }

    /**
     * uploads mp4 file to a DigitalOcean Space.
     *
     * @param file the mp4 file to be uploaded
     * @return upload response containing the original filename, public URL of the uploaded file, and size
     * @implNote This method compresses the video using FFmpeg before uploading it in chunks to avoid memory issues.
     * @author Priyansu Chowdhury
     * @since 22-08-25
     */
    public CompressedUploadResponse uploadVideo(MultipartFile file) throws IOException {
        String originalFilename = Objects.requireNonNull(file.getOriginalFilename());
        file.getContentType();

        if (!isValidVideoFile(file.getBytes())) {
            throw new IllegalArgumentException("Invalid video file type: " + originalFilename);
        }

        if (file.getSize() > MAX_VIDEO_SIZE) {
            throw new IllegalArgumentException("File size exceeds the maximum limit of " + MAX_VIDEO_SIZE + " bytes");
        }

        File compressedFile = null;
        String key = "video/" + UUID.randomUUID() + "-" + originalFilename.strip().replaceAll("\\s+", "-");
        String uploadId = null;

        try {
            // Step 1: Compress the video first
            compressedFile = compressVideo(file);

            // Step 2: Initiate multipart upload
            CreateMultipartUploadRequest createRequest = CreateMultipartUploadRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType("video/mp4")
                    .acl(ObjectCannedACL.PUBLIC_READ)
                    .build();

            CreateMultipartUploadResponse createResponse = s3Client.createMultipartUpload(createRequest);
            uploadId = createResponse.uploadId();

            List<CompletedPart> completedParts = new ArrayList<>();
            long partSize = 5 * 1024 * 1024; // 5 MB
            byte[] buffer = new byte[(int) partSize];

            try (InputStream input = new FileInputStream(compressedFile)) {
                int partNumber = 1;
                int bytesRead;

                while ((bytesRead = input.read(buffer)) != -1) {
                    byte[] partBytes = Arrays.copyOf(buffer, bytesRead);

                    UploadPartRequest uploadPartRequest = UploadPartRequest.builder()
                            .bucket(bucketName)
                            .key(key)
                            .uploadId(uploadId)
                            .partNumber(partNumber)
                            .contentLength((long) bytesRead)
                            .build();

                    UploadPartResponse uploadPartResponse = s3Client.uploadPart(uploadPartRequest,
                            RequestBody.fromBytes(partBytes));

                    completedParts.add(CompletedPart.builder()
                            .partNumber(partNumber)
                            .eTag(uploadPartResponse.eTag())
                            .build());

                    partNumber++;
                }
            }

            // Step 3: Complete upload
            CompletedMultipartUpload completedUpload = CompletedMultipartUpload.builder()
                    .parts(completedParts)
                    .build();

            CompleteMultipartUploadRequest completeRequest = CompleteMultipartUploadRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .uploadId(uploadId)
                    .multipartUpload(completedUpload)
                    .build();

            s3Client.completeMultipartUpload(completeRequest);

            String publicUrl = String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName, region, key);
            long compressedSize = compressedFile.length();

            return new CompressedUploadResponse(originalFilename, publicUrl, compressedSize);

        } catch (Exception ex) {
            log.error("Upload failed, aborting multipart upload", ex);

            // Abort multipart upload if it was initiated
            if (uploadId != null) {
                try {
                    AbortMultipartUploadRequest abortRequest = AbortMultipartUploadRequest.builder()
                            .bucket(bucketName)
                            .key(key)
                            .uploadId(uploadId)
                            .build();
                    s3Client.abortMultipartUpload(abortRequest);
                } catch (Exception abortEx) {
                    log.warn("Failed to abort multipart upload", abortEx);
                }
            }

            throw new RuntimeException("Failed to upload video file", ex);
        } finally {
            // Cleanup temporary file
            if (compressedFile != null && compressedFile.exists()) {
                try {
                    compressedFile.delete();
                } catch (Exception e) {
                    log.warn("Failed to delete temporary file: {}", compressedFile.getAbsolutePath(), e);
                }
            }
        }
    }

    /**
     * Deletes a file from DigitalOcean Space given its public URL.
     *
     * @param publicUrl the full public URL of the file to delete
     * @implNote Extracts the object key from the URL and sends a DeleteObject request to S3.
     * @author SUNIT MAL
     * @since 13-08-25
     */
    public void deleteFile(String publicUrl) {
        if (publicUrl != null && (publicUrl.startsWith("http://143.244.143.244:8080")
                || publicUrl.startsWith("https://be.arcmedix.com/"))) {
            log.info("Skipping deletion for local URL: {}", publicUrl);
            return;
        }
        String objectKey = getString(publicUrl);

        log.info("Deleting object from bucket={} key={}", bucketName, objectKey);
        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .build();

            s3Client.deleteObject(deleteObjectRequest);
            log.info("Successfully deleted {}", publicUrl);

        } catch (NoSuchKeyException e) {
            log.warn("File not found for deletion: {}", publicUrl);
        } catch (Exception e) {
            log.error("Failed to delete file: {}", publicUrl, e);
        }
    }

    public FolderResponse getDocs(String saudaId) {
        String prefix = "docs/" + (saudaId.endsWith("/") ? saudaId : saudaId + "/");

        ListObjectsV2Request request = ListObjectsV2Request.builder()
                .bucket(bucketName)
                .prefix(prefix)
                .build();

        // Extract the current folder name from the path
        String currentFolderName = extractFolderName("docs/" + saudaId);

        // Get all objects from S3
        List<S3Object> objects = s3Client.listObjectsV2Paginator(request)
                .contents()
                .stream()
                .toList();

        // Group files by their immediate subfolder
        Map<String, List<String>> subfolderMap = new HashMap<>();

        for (S3Object obj : objects) {
            String key = obj.key();

            // Skip if it's the folder itself
            if (key.equals(prefix)) {
                continue;
            }

            // Remove the prefix to get relative path
            String relativePath = key.substring(prefix.length());

            // Check if this is in a subfolder or directly in current folder
            int slashIndex = relativePath.indexOf('/');

            if (slashIndex > 0) {
                // It's in a subfolder
                String subfolderName = relativePath.substring(0, slashIndex);
                String fileName = relativePath.substring(slashIndex + 1);

                // Only add if it's a file (not another subfolder)
                if (!fileName.isEmpty() && !fileName.contains("/")) {
                    String fullUrl = String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName, region, key);
                    subfolderMap.computeIfAbsent(subfolderName, k -> new ArrayList<>()).add(fullUrl);
                }
            }
        }

        // Convert to SubFolder list
        List<SubFolder> subFolders = subfolderMap.entrySet().stream()
                .map(entry -> new SubFolder(entry.getValue(), entry.getKey()))
                .collect(Collectors.toList());

        return new FolderResponse(subFolders, currentFolderName);
    }

    // Helper methods

    /**
     * Compresses a video file using JavaCV (FFmpeg-platform).
     *
     * @param file the video file to be compressed
     * @return the compressed video file
     * @throws IOException if an error occurs during file processing
     * @implNote This method uses JavaCV with embedded FFmpeg to compress the video file.
     * No external FFmpeg installation required as ffmpeg-platform is included.
     * The compression uses H.264 codec with CRF 28 for balanced quality and size.
     * @author SUNIT MAL
     * @since 22-08-25
     */
    private File compressVideo(MultipartFile file) throws IOException {
        File inputFile = null;
        File outputFile = null;

        try {
            // Save input file temporarily
            inputFile = File.createTempFile("input-", getFileExtension(file.getOriginalFilename()));
            file.transferTo(inputFile);

            // Create output file
            outputFile = File.createTempFile("compressed-", ".mp4");

            // Use try-with-resources for proper resource management
            try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(inputFile)) {
                grabber.start();

                // Get video properties
                int videoWidth = grabber.getImageWidth();
                int videoHeight = grabber.getImageHeight();
                double frameRate = grabber.getFrameRate();
                int audioChannels = grabber.getAudioChannels();
                int sampleRate = grabber.getSampleRate();

                // Use try-with-resources for recorder as well
                try (FFmpegFrameRecorder recorder = new FFmpegFrameRecorder(outputFile, videoWidth, videoHeight, audioChannels)) {
                    recorder.setVideoCodec(avcodec.AV_CODEC_ID_H264);
                    recorder.setFormat("mp4");
                    recorder.setFrameRate(frameRate);

                    // Video compression settings
                    recorder.setVideoOption("crf", "28"); // Constant Rate Factor (lower = better quality, larger size)
                    recorder.setVideoOption("preset", "fast"); // Encoding speed vs compression efficiency
                    recorder.setVideoOption("profile", "high"); // H.264 profile
                    recorder.setVideoOption("level", "4.1"); // H.264 level

                    // Audio settings if audio is present
                    if (audioChannels > 0 && sampleRate > 0) {
                        recorder.setAudioCodec(avcodec.AV_CODEC_ID_AAC);
                        recorder.setSampleRate(sampleRate);
                        recorder.setAudioChannels(audioChannels);
                        recorder.setAudioBitrate(128000); // 128 kbps audio bitrate
                    }

                    recorder.start();

                    // Process frames
                    Frame frame;
                    while ((frame = grabber.grab()) != null) {
                        recorder.record(frame);
                    }

                    log.info("Video compression completed successfully. Input size: {} bytes, Output size: {} bytes",
                            inputFile.length(), outputFile.length());
                }
            }

            return outputFile;

        } catch (Exception e) {
            log.error("Error during video compression: {}", e.getMessage(), e);
            // Clean up output file if compression failed
            if (outputFile != null && outputFile.exists()) {
                try {
                    if (!outputFile.delete()) {
                        log.warn("Failed to delete failed compression output file: {}", outputFile.getAbsolutePath());
                    }
                } catch (Exception cleanupEx) {
                    log.warn("Error deleting failed compression output file: {}", cleanupEx.getMessage());
                }
            }
            throw new IOException("Video compression failed: " + e.getMessage(), e);
        } finally {
            // Clean up temporary input file
            if (inputFile != null && inputFile.exists()) {
                try {
                    if (!inputFile.delete()) {
                        log.warn("Failed to delete temporary input file: {}", inputFile.getAbsolutePath());
                    }
                } catch (Exception e) {
                    log.warn("Error deleting temporary input file: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * Validates if the uploaded file is a valid video file based on its content type and extension.
     *
     * @param fileBytes the byte array of the uploaded file
     * @return true if the file is a valid video, false otherwise
     */
    private boolean isValidVideoFile(byte[] fileBytes) {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(fileBytes);
             FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(bais)) {

            grabber.start();  // if it fails, it's not a valid video

            // basic check: video has width/height or audio streams
            boolean hasVideo = grabber.getImageWidth() > 0 && grabber.getImageHeight() > 0;
            boolean hasAudio = grabber.getAudioChannels() > 0;

            grabber.stop();

            return hasVideo || hasAudio;
        } catch (Exception e) {
            return false; // not a valid video
        }
    }

    /**
     * Extracts the object key from a public URL.
     *
     * @param publicUrl the full public URL of the file
     * @return the object key used in S3
     * @throws IllegalArgumentException if the URL does not match the configured bucket
     */
    private String getString(String publicUrl) {
        if (publicUrl == null || publicUrl.isBlank()) {
            throw new IllegalArgumentException("Public URL cannot be null or empty");
        }

        // Example public URL:
        // https://<bucket>.s3.<region>.amazonaws.com/compressed/uuid-file.jpg
        String bucketUrlPrefix = String.format("https://%s.s3.%s.amazonaws.com/", bucketName, region);
        String bucketCDNUrlPrefix = String.format("https://%s.s3.%s.cdn.amazonaws.com/", bucketName, region);
        String objectKey;
        if (publicUrl.startsWith(bucketUrlPrefix)) {
            log.info("Bucket URL prefix: {}", bucketUrlPrefix);
            objectKey = publicUrl.substring(bucketUrlPrefix.length());
        } else if (publicUrl.startsWith(bucketCDNUrlPrefix)) {
            log.info("Bucket CDN URL prefix: {}", bucketCDNUrlPrefix);
            objectKey = publicUrl.substring(bucketCDNUrlPrefix.length());
        } else {
            throw new IllegalArgumentException("Invalid URL: does not match configured bucket");
        }
        return objectKey;
    }

    /**
     * Copies a byte array to a new array of specified length.
     *
     * @param src    the source byte array
     * @param length the desired length of the new array
     * @return a new byte array containing the first 'length' bytes of 'src'
     */
    private byte[] copyOf(byte[] src, int length) {
        byte[] copy = new byte[length];
        System.arraycopy(src, 0, copy, 0, length);
        return copy;
    }

    /**
     * Extracts file extension from filename.
     *
     * @param filename the filename to extract extension from
     * @return the file extension including the dot (e.g., ".mp4"), or ".tmp" if no extension found
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return ".tmp";
        }
        int lastDotIndex = filename.lastIndexOf('.');
        return lastDotIndex > 0 ? filename.substring(lastDotIndex) : ".tmp";
    }

    /**
     * Extracts the folder name from a folder path.
     * Example: "docs/S240AAL/" -> "S240AAL"
     */
    private String extractFolderName(String folderPath) {
        String path = folderPath.endsWith("/") ? folderPath.substring(0, folderPath.length() - 1) : folderPath;
        int lastSlash = path.lastIndexOf('/');
        return lastSlash >= 0 ? path.substring(lastSlash + 1) : path;
    }

    private String generateFileName(String originalFileName) {
        String uuid = UUID.randomUUID().toString();
        String timestamp = String.valueOf(System.currentTimeMillis());
        String extension = getFileExtension(originalFileName);
        return uuid + "-" + timestamp + extension;
    }

    /**
     * Response structure for folder contents with nested subfolders
     */
    public record FolderResponse(
            List<SubFolder> subFolder,
            String folderName
    ) {
    }

    /**
     * Represents a subfolder containing images
     */
    public record SubFolder(
            List<String> images,
            String folderName
    ) {
    }

}
