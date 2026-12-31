package com.cineatlas.backend.service;

import com.cineatlas.backend.entity.User;
import com.cineatlas.backend.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserAccessService {

    private final UserRepository userRepository;
    private final EntityManager entityManager;

    public UserAccessService(UserRepository userRepository,
                             EntityManager entityManager) {
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    public User currentUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                authentication instanceof AnonymousAuthenticationToken) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Giris yapmalisiniz.");
        }

        User user = userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Hesap aktif degil.");
        }

        return user;
    }

    public User lockCurrentUser() {
        User user = currentUser();
        entityManager.lock(user, LockModeType.PESSIMISTIC_WRITE);
        return user;
    }

    public boolean isAdmin(User user) {
        return "ADMIN".equals(user.getRole().getRoleName());
    }

    public void requireOwner(User user, Integer ownerId) {
        if (!user.getUserId().equals(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Bu islem icin yetkiniz yok.");
        }
    }

    public void requireOwnerOrAdmin(User user, Integer ownerId) {
        if (!isAdmin(user)) {
            requireOwner(user, ownerId);
        }
    }
}