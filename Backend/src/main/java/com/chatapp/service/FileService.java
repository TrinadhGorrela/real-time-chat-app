package com.chatapp.service;

import com.chatapp.entity.MessageType;
import com.chatapp.exception.FileStorageException;
import com.chatapp.repository.MessageRepository;
import com.chatapp.security.JwtUtil;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "webp", "pdf", "doc", "docx", "txt",
            "mp4", "webm", "ogg", "mov", "mkv", "avi",
            "mp3", "wav", "ppt", "pptx", "xls", "xlsx");

    private final MessageRepository messageRepository;
    private final JwtUtil jwtUtil;

    @Value("${app.upload-dir}")
    private String uploadDir;

    @Value("${app.max-user-storage-mb:500}")
    private long maxUserStorageMb;

    private Path fileStorageLocation;

    public FileService(MessageRepository messageRepository, JwtUtil jwtUtil) {
        this.messageRepository = messageRepository;
        this.jwtUtil = jwtUtil;
    }

    @PostConstruct
    public void init() {
        try {
            this.fileStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(fileStorageLocation);
        } catch (IOException e) {
            throw new FileStorageException("Could not initialize storage", e);
        }
    }

    public String save(@NonNull MultipartFile file, String ownerEmail) {
        String rawFilename = file.getOriginalFilename();
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new FileStorageException("File name is empty");
        }

        String originalFilename = StringUtils.cleanPath(rawFilename);
        String extension = getFileExtension(originalFilename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new FileStorageException("Invalid file type");
        }
        validateContent(file, extension);
        validateQuota(ownerEmail, file.getSize());

        String filename = System.currentTimeMillis() + "_" +
                UUID.randomUUID().toString().substring(0, 8) + "." + extension;
        Path targetLocation = fileStorageLocation.resolve(filename).normalize();
        if (!targetLocation.startsWith(fileStorageLocation)) {
            throw new FileStorageException("Invalid storage path");
        }

        try {
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new FileStorageException("Could not store file", e);
        }

        return "/files/" + filename;
    }

    public Resource load(String filename) {
        Path filePath = resolveSafe(filename);
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new FileStorageException("File not found");
        } catch (IOException e) {
            throw new FileStorageException("Error loading file", e);
        }
    }

    public boolean delete(String filename) {
        Path filePath = resolveSafe(filename);
        try {
            return Files.deleteIfExists(filePath);
        } catch (IOException e) {
            throw new FileStorageException("Error deleting file", e);
        }
    }

    public String signUrl(String fileUrl, String email) {
        if (fileUrl == null || fileUrl.isBlank()) {
            return "";
        }
        String filename = extractFilename(fileUrl);
        String token = jwtUtil.generateFileToken(email, filename);
        return "/files/" + filename + "?token=" + token;
    }

    public String normalizeStoredUrl(String fileUrl, String email) {
        if (fileUrl == null || fileUrl.isBlank()) {
            return "";
        }
        if (!fileUrl.startsWith("/files/")) {
            throw new FileStorageException("Invalid file URL");
        }
        String filename = extractFilename(fileUrl);
        resolveSafe(filename);

        int queryIndex = fileUrl.indexOf('?');
        if (queryIndex < 0) {
            throw new FileStorageException("File URL is not signed");
        }
        String token = extractToken(fileUrl.substring(queryIndex + 1));
        if (!jwtUtil.validateFileToken(token, filename)
                || !email.equalsIgnoreCase(jwtUtil.extractUsername(token))) {
            throw new FileStorageException("Invalid file URL");
        }
        return "/files/" + filename;
    }

    public boolean deleteByUrl(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) {
            return false;
        }
        return delete(extractFilename(fileUrl));
    }

    public MessageType getMessageType(String filename) {
        String extension = getFileExtension(filename).toLowerCase();
        if (Set.of("jpg", "jpeg", "png", "gif", "webp").contains(extension)) {
            return MessageType.IMAGE;
        }
        if (Set.of("mp4", "webm", "mov", "mkv", "avi").contains(extension)) {
            return MessageType.VIDEO;
        }
        if (Set.of("mp3", "wav", "ogg").contains(extension)) {
            return MessageType.AUDIO;
        }
        if (Set.of("pdf", "doc", "docx", "txt", "ppt", "pptx", "xls", "xlsx").contains(extension)) {
            return MessageType.DOCUMENT;
        }
        return MessageType.FILE;
    }

    public boolean isInline(String filename) {
        return getMessageType(filename) == MessageType.IMAGE;
    }

    public String getContentTypeFromFilename(String filename) {
        String extension = getFileExtension(filename).toLowerCase();
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            case "pdf" -> "application/pdf";
            case "txt" -> "text/plain";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "ppt" -> "application/vnd.ms-powerpoint";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "xls" -> "application/vnd.ms-excel";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "mp4" -> "video/mp4";
            case "webm" -> "video/webm";
            case "ogg" -> "audio/ogg";
            case "mov" -> "video/quicktime";
            case "mkv" -> "video/x-matroska";
            case "avi" -> "video/x-msvideo";
            case "mp3" -> "audio/mpeg";
            case "wav" -> "audio/wav";
            default -> "application/octet-stream";
        };
    }

    private void validateQuota(String ownerEmail, long fileSize) {
        long used = messageRepository.sumFileSizeBySender(ownerEmail);
        if (used + fileSize > maxUserStorageMb * 1024L * 1024L) {
            throw new FileStorageException("Storage quota exceeded");
        }
    }

    private void validateContent(MultipartFile file, String extension) {
        byte[] header = readHeader(file);
        if (header.length < 4) {
            throw new FileStorageException("File content is invalid");
        }

        boolean valid;
        switch (extension) {
            case "jpg", "jpeg" -> valid = header.length >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
            case "png" -> valid = Arrays.equals(
                    Arrays.copyOf(header, 8),
                    new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
            case "gif" -> valid = header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8';
            case "pdf" -> valid = header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F';
            case "docx", "pptx", "xlsx" -> valid = header[0] == 'P' && header[1] == 'K';
            default -> valid = true;
        }
        if (!valid) {
            throw new FileStorageException("File content does not match its extension");
        }
    }

    private byte[] readHeader(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            return Arrays.copyOf(inputStream.readNBytes(8), 8);
        } catch (IOException e) {
            throw new FileStorageException("Could not read file content", e);
        }
    }

    private Path resolveSafe(String filename) {
        if (filename == null || filename.isBlank()
                || filename.contains("/") || filename.contains("\\") || filename.contains("..")) {
            throw new FileStorageException("Invalid filename");
        }
        Path resolved = fileStorageLocation.resolve(filename).normalize();
        if (!resolved.startsWith(fileStorageLocation) || resolved.equals(fileStorageLocation)) {
            throw new FileStorageException("Invalid filename");
        }
        return resolved;
    }

    private String extractFilename(String fileUrl) {
        String path = fileUrl;
        int queryIndex = path.indexOf('?');
        if (queryIndex >= 0) {
            path = path.substring(0, queryIndex);
        }
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private String extractToken(String query) {
        for (String parameter : query.split("&")) {
            String[] parts = parameter.split("=", 2);
            if (parts.length == 2 && "token".equals(parts[0])) {
                return parts[1];
            }
        }
        return "";
    }

    private String getFileExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        return lastDot > 0 ? filename.substring(lastDot + 1) : "";
    }
}
