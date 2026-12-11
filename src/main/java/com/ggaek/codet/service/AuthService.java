package com.ggaek.codet.service;

import com.ggaek.codet.dto.RegisterRequest;
import com.ggaek.codet.exception.UserAlreadyExistsException;
import com.ggaek.codet.model.User;
import com.ggaek.codet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException(request.getEmail());
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .nickname(request.getNickname())
                .agreementAccepted(request.isAgreementAccepted())
                .enabled(true)
                .role("USER")
                .build();

        userRepository.save(user);
    }
}