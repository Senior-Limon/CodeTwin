package com.ggaek.codet.service;

import com.ggaek.codet.model.Project;
import com.ggaek.codet.model.User;
import com.ggaek.codet.repository.ProjectRepository;
import com.ggaek.codet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class UploadService {

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;

    private static final String UPLOAD_ROOT = "uploads";
    private static final int MIN_JAVA_FILES = 4;

    @Transactional
    public void processZip(String email, String projectName, MultipartFile file) throws IOException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (file.isEmpty() || !file.getOriginalFilename().toLowerCase().endsWith(".zip")) {
            throw new RuntimeException("Only .zip files are accepted");
        }

        if (file.getSize() > 50 * 1024 * 1024) {
            throw new RuntimeException("File is too large. Maximum size is 50 MB");
        }

        Path userDir = Paths.get(UPLOAD_ROOT, email);
        Files.createDirectories(userDir);

        Path projectDir = userDir.resolve(projectName);
        if (Files.exists(projectDir)) {
            throw new RuntimeException("Project with this name already exists");
        }

        int javaFileCount = extractZip(file, projectDir);

        if (javaFileCount < MIN_JAVA_FILES) {
            deleteDirectory(projectDir);
            throw new RuntimeException("Project must contain at least " + MIN_JAVA_FILES + " Java files. Found: " + javaFileCount);
        }

        Project project = Project.builder()
                .name(projectName)
                .storagePath(projectDir.toString())
                .user(user)
                .build();

        projectRepository.save(project);
        log.info("Project '{}' saved for user {}", projectName, email);
    }

    private int extractZip(MultipartFile file, Path targetDir) throws IOException {
        int javaCount = 0;
        Files.createDirectories(targetDir);

        try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path entryPath = targetDir.resolve(entry.getName()).normalize();
                if (!entryPath.startsWith(targetDir)) {
                    throw new IOException("Invalid zip entry: " + entry.getName());
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(entryPath);
                } else {
                    Files.createDirectories(entryPath.getParent());
                    Files.copy(zis, entryPath);
                    if (entry.getName().toLowerCase().endsWith(".java")) {
                        javaCount++;
                    }
                }
                zis.closeEntry();
            }
        }

        return javaCount;
    }

    private void deleteDirectory(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        Files.walk(dir)
                .sorted(java.util.Comparator.reverseOrder())
                .map(Path::toFile)
                .forEach(File::delete);
    }
}