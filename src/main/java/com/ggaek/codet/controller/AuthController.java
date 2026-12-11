package com.ggaek.codet.controller;

import com.ggaek.codet.dto.LoginRequest;
import com.ggaek.codet.dto.RegisterRequest;
import com.ggaek.codet.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AuthenticationManager authenticationManager;

    @GetMapping({"/login", "/register"})
    public String showAuthPage(@RequestParam(defaultValue = "login") String mode, Model model) {
        model.addAttribute("login", new LoginRequest());
        model.addAttribute("register", new RegisterRequest());
        model.addAttribute("activeMode", mode);
        return "auth";
    }

    @PostMapping("/register")
    public String processRegister(@Valid @ModelAttribute("register") RegisterRequest request,
                                  BindingResult result, Model model) {
        if (result.hasErrors() || !request.isAgreementAccepted()) {
            if (!request.isAgreementAccepted()) {
                result.rejectValue("agreementAccepted", "error.user", "You must accept the agreement");
            }
            model.addAttribute("login", new LoginRequest());
            model.addAttribute("activeMode", "register");
            return "auth";
        }

        try {
            authService.register(request);

            Authentication auth = new UsernamePasswordAuthenticationToken(
                    request.getEmail(), request.getPassword());
            SecurityContextHolder.getContext().setAuthentication(
                    authenticationManager.authenticate(auth));

            return "redirect:/profile";
        } catch (Exception e) {
            model.addAttribute("login", new LoginRequest());
            model.addAttribute("activeMode", "register");
            model.addAttribute("globalError", e.getMessage());
            return "auth";
        }
    }
}