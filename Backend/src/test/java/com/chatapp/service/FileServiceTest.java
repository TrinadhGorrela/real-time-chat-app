package com.chatapp.service;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.chatapp.exception.FileStorageException;
import com.chatapp.repository.MessageRepository;
import com.chatapp.security.JwtUtil;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private JwtUtil jwtUtil;

    @TempDir
    private Path tempDir;

    @Test
    void rejectsPathTraversal() {
        FileService service = new FileService(messageRepository, jwtUtil);
        ReflectionTestUtils.setField(service, "uploadDir", tempDir.toString());
        service.init();

        assertThrows(FileStorageException.class, () -> service.load("../secret.txt"));
        assertThrows(FileStorageException.class, () -> service.delete("../secret.txt"));
    }
}
