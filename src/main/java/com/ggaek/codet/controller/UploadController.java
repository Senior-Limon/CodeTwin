package com.ggaek.codet.controller;

import com.ggaek.codet.model.Project;
import com.ggaek.codet.service.ProjectAnalyzer;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequiredArgsConstructor
public class UploadController {

    private final ProjectAnalyzer projectAnalyzer;

    @GetMapping("/upload")
    public String showUpload() {
        return "upload";
    }

    @PostMapping("/upload")
    public String processUpload(@RequestParam("file") MultipartFile file,
                                @RequestParam("projectName") String projectName,
                                Model model) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();

        try {
            Project project = projectAnalyzer.analyze(email, projectName, file);
            return "redirect:/project/" + project.getId();
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "upload";
        }
    }
}