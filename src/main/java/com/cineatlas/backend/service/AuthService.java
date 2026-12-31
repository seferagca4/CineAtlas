package com.cineatlas.backend.service;

import com.cineatlas.backend.dto.RegisterRequest;
import com.cineatlas.backend.dto.LoginRequest;
import com.cineatlas.backend.dto.LoginResponse;
import com.cineatlas.backend.entity.Role;
import com.cineatlas.backend.entity.User;
import com.cineatlas.backend.repository.RoleRepository;
import com.cineatlas.backend.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // KULLANICI KAYIT ISLEMI
    @Transactional
    public String register(RegisterRequest request) {

        if (request.getUsername() == null ||
                request.getUsername().isBlank() ||
                request.getFullName() == null ||
                request.getFullName().isBlank() ||
                request.getEmail() == null ||
                request.getEmail().isBlank() ||
                request.getPassword() == null ||
                request.getPassword().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tum alanlar doldurulmalidir."
            );
        }

        if (request.getUsername().length() > 50 ||
                request.getFullName().length() > 100 ||
                request.getEmail().length() > 150 ||
                !request.getEmail().matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Kullanici bilgileri gecersiz."
            );
        }

        if (request.getPassword().length() < 8 ||
                request.getPassword()
                        .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sifre en az 8 karakter ve en fazla 72 bayt olmalidir."
            );
        }

        if (userRepository.existsByUsername(
                request.getUsername())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Bu kullanici adi zaten kullaniliyor."
            );
        }

        if (userRepository.existsByEmail(
                request.getEmail())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Bu e-posta adresi zaten kullaniliyor."
            );
        }

        Role userRole = roleRepository
                .findByRoleName("USER")
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "USER rolu bulunamadi."
                        ));

        User user = new User();

        user.setUsername(request.getUsername());
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());

        user.setPasswordHash(
                passwordEncoder.encode(request.getPassword())
        );

        user.setRole(userRole);
        user.setIsActive(true);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);

        return "Kullanici basariyla kaydedildi.";
    }

    // KULLANICI GIRIS ISLEMI
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        if (request.getUsername() == null ||
                request.getUsername().isBlank() ||
                request.getPassword() == null ||
                request.getPassword().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Kullanici adi ve sifre zorunludur."
            );
        }

        User user = userRepository
                .findByUsername(request.getUsername())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Kullanici adi veya sifre hatali."
                        ));

        if (!Boolean.TRUE.equals(user.getIsActive()) ||
                !passwordEncoder.matches(
                        request.getPassword(),
                        user.getPasswordHash())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Kullanici adi veya sifre hatali."
            );
        }

        return new LoginResponse(
                user.getUserId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().getRoleName(),
                "Giris basarili."
        );
    }
}