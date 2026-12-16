package com.ggaek.codet.service;

import com.ggaek.codet.model.Project;
import com.ggaek.codet.model.User;
import com.ggaek.codet.repository.ProjectRepository;
import com.ggaek.codet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;

    @Transactional
    public void toggleUser(Long id) {
        User user = userRepository.findById(id).orElseThrow();
        user.setEnabled(!user.isEnabled());
        userRepository.save(user);
        log.info("User {} toggled to {}", user.getEmail(), user.isEnabled());
    }

    @Transactional
    public void changeRole(Long id, String role) {
        User user = userRepository.findById(id).orElseThrow();
        if (!role.equals("USER") && !role.equals("ADMIN")) {
            throw new RuntimeException("Invalid role");
        }
        user.setRole(role);
        userRepository.save(user);
        log.info("User {} role changed to {}", user.getEmail(), role);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id).orElseThrow();
        log.info("Deleting user {} and all their projects", user.getEmail());

        // Удаляем все проекты пользователя
        projectRepository.findByUserId(id).forEach(project -> {
            try {
                deleteProjectDir(project.getStoragePath());
            } catch (IOException e) {
                log.error("Failed to delete project dir: {}", project.getStoragePath(), e);
            }
        });

        projectRepository.deleteByUserId(id);
        userRepository.delete(user);
    }

    @Transactional
    public void deleteProject(Long id) {
        Project project = projectRepository.findById(id).orElseThrow();
        try {
            deleteProjectDir(project.getStoragePath());
        } catch (IOException e) {
            log.error("Failed to delete project dir: {}", project.getStoragePath(), e);
        }
        projectRepository.delete(project);
        log.info("Project {} deleted", project.getName());
    }

    private void deleteProjectDir(String path) throws IOException {
        if (path == null) return;
        Path dir = Path.of(path);
        if (!Files.exists(dir)) return;
        Files.walk(dir)
                .sorted(Comparator.reverseOrder())
                .map(Path::toFile)
                .forEach(File::delete);
    }
}