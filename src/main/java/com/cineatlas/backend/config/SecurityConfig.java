package com.cineatlas.backend.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers(
                                "/api/auth/register",
                                "/api/auth/login"
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // FRONTEND
                        .requestMatchers(
                                HttpMethod.GET,
                                "/",
                                "/index.html",
                                "/styles.css",
                                "/app.js",
                                "/favicon.ico"
                        ).permitAll()

                        // KAYIT VE GIRIS
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login"
                        ).permitAll()

                        // HERKESE ACIK FILM BILGILERI
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/movies",
                                "/api/movies/**",
                                "/api/genres",
                                "/api/genres/**",
                                "/api/actors",
                                "/api/actors/**"
                        ).permitAll()

                        // SADECE ADMIN YETKILERI
                        .requestMatchers(
                                "/api/movies",
                                "/api/movies/**",
                                "/api/genres",
                                "/api/genres/**",
                                "/api/actors",
                                "/api/actors/**",
                                "/api/users",
                                "/api/users/**"
                        ).hasRole("ADMIN")

                        // DIGER ISTEKLER
                        .anyRequest().authenticated()
                )

                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}