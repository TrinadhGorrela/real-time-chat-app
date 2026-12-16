package com.chatapp.controller;

import com.chatapp.dto.FileUploadResponse;
import com.chatapp.entity.MessageType;
import com.chatapp.exception.ForbiddenException;
import com.chatapp.security.JwtUtil;
import com.chatapp.service.FileService;
import java.security.Principal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/files")
public class FileController {

    @Autowired
    private FileService fileService;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/upload")
    public ResponseEntity<FileUploadResponse> uploadFile(
            @RequestParam("file") MultipartFile file,
            Principal principal) {
        String email = principal.getName();
        String fileUrl = fileService.save(file, email);
        MessageType type = fileService.getMessageType(fileUrl);
        return ResponseEntity.ok(new FileUploadResponse(
                type.name(),
                fileService.signUrl(fileUrl, email),
                file.getOriginalFilename(),
                file.getSize()));
    }

    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> serveFile(
            @PathVariable String filename,
            @RequestParam("token") String token) {
        if (!jwtUtil.validateFileToken(token, filename)) {
            throw new ForbiddenException("Invalid or expired file link");
        }

        Resource file = fileService.load(filename);
        String contentType = fileService.getContentTypeFromFilename(filename);
        String disposition = fileService.isInline(filename) ? "inline" : "attachment";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition + "; filename=\"" + filename + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(file);
    }
}
