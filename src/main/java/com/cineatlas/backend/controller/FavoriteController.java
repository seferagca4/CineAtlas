package com.cineatlas.backend.controller;

import com.cineatlas.backend.dto.FavoriteDTO;
import com.cineatlas.backend.entity.Favorite;
import com.cineatlas.backend.service.FavoriteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public List<FavoriteDTO> getAllFavorites() {
        return favoriteService.getAllFavorites()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<FavoriteDTO> getFavoriteById(
            @PathVariable Integer id) {

        return favoriteService.getFavoriteById(id)
                .map(this::convertToDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}")
    public List<FavoriteDTO> getFavoritesByUserId(
            @PathVariable Integer userId) {

        return favoriteService.getFavoritesByUserId(userId)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @PostMapping
    public ResponseEntity<FavoriteDTO> addFavorite(
            @RequestBody FavoriteDTO request) {

        Favorite favorite =
                favoriteService.addFavorite(request.getMovieId());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(convertToDTO(favorite));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFavorite(
            @PathVariable Integer id) {

        favoriteService.deleteFavorite(id);

        return ResponseEntity.noContent().build();
    }

    private FavoriteDTO convertToDTO(Favorite favorite) {
        FavoriteDTO dto = new FavoriteDTO();

        dto.setFavoriteId(favorite.getFavoriteId());
        dto.setUserId(favorite.getUser().getUserId());
        dto.setMovieId(favorite.getMovie().getMovieId());

        return dto;
    }
}