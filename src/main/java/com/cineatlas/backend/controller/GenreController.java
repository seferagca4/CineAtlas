package com.cineatlas.backend.controller;

import com.cineatlas.backend.dto.GenreDTO;
import com.cineatlas.backend.entity.Genre;
import com.cineatlas.backend.service.GenreService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/genres")
public class GenreController {

    private final GenreService genreService;

    public GenreController(GenreService genreService) {
        this.genreService = genreService;
    }

    @GetMapping
    public List<GenreDTO> getAllGenres() {
        return genreService.getAllGenres()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<GenreDTO> getGenreById(
            @PathVariable Integer id) {

        return genreService.getGenreById(id)
                .map(this::convertToDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }

    private GenreDTO convertToDTO(Genre genre) {
        return new GenreDTO(
                genre.getGenreId(),
                genre.getGenreName()
        );
    }
}