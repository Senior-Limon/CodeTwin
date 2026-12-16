package com.ggaek.codet.controller;

import com.ggaek.codet.model.Project;
import com.ggaek.codet.model.User;
import com.ggaek.codet.repository.ProjectRepository;
import com.ggaek.codet.repository.UserRepository;
import com.ggaek.codet.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("totalProjects", projectRepository.count());
        model.addAttribute("recentUsers", userRepository.findAllByOrderByCreatedAtDesc().stream().limit(5).toList());
        model.addAttribute("recentProjects", projectRepository.findAllByOrderByCreatedAtDesc().stream().limit(5).toList());
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userRepository.findAllByOrderByCreatedAtDesc());
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        adminService.toggleUser(id);
        redirectAttributes.addFlashAttribute("success", "User status updated");
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam String role, RedirectAttributes redirectAttributes) {
        adminService.changeRole(id, role);
        redirectAttributes.addFlashAttribute("success", "User role updated");
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        adminService.deleteUser(id);
        redirectAttributes.addFlashAttribute("success", "User deleted");
        return "redirect:/admin/users";
    }

    @GetMapping("/projects")
    public String projects(Model model) {
        model.addAttribute("projects", projectRepository.findAllByOrderByCreatedAtDesc());
        return "admin/projects";
    }

    @PostMapping("/projects/{id}/delete")
    public String deleteProject(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        adminService.deleteProject(id);
        redirectAttributes.addFlashAttribute("success", "Project deleted");
        return "redirect:/admin/projects";
    }
}