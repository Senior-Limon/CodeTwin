package com.ggaek.codet.controller;

import com.ggaek.codet.model.Project;
import com.ggaek.codet.model.User;
import com.ggaek.codet.repository.ProjectRepository;
import com.ggaek.codet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class ProfileController {

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;

    @GetMapping("/profile")
    public String profile(Model model) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email).orElseThrow();
        List<Project> projects = projectRepository.findByUserId(user.getId());

        model.addAttribute("user", user);
        model.addAttribute("projects", projects);
        model.addAttribute("projectCount", projects.size());
        return "profile";
    }
}