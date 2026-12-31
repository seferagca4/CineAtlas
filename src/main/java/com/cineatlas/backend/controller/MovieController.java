package com.cineatlas.backend.controller;

import com.cineatlas.backend.dto.MovieDTO;
import com.cineatlas.backend.entity.Movie;
import com.cineatlas.backend.service.MovieService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @GetMapping
    public List<MovieDTO> getAllMovies() {
        return movieService.getAllMovies()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<MovieDTO> getMovieById(
            @PathVariable Integer id) {

        return movieService.getMovieById(id)
                .map(this::convertToDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public List<MovieDTO> searchMoviesByTitle(
            @RequestParam String title) {

        return movieService.searchMoviesByTitle(title)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/director")
    public List<MovieDTO> searchMoviesByDirector(
            @RequestParam String director) {

        return movieService.searchMoviesByDirector(director)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/year")
    public List<MovieDTO> getMoviesByReleaseYear(
            @RequestParam Integer year) {

        return movieService.getMoviesByReleaseYear(year)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/top-rated")
    public List<MovieDTO> getTopRatedMovies() {
        return movieService.getTopRatedMovies()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/latest")
    public List<MovieDTO> getLatestMovies() {
        return movieService.getLatestMovies()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/popular")
    public List<MovieDTO> getPopularMovies() {
        return movieService.getPopularMovies()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @PostMapping
    public ResponseEntity<MovieDTO> createMovie(
            @RequestBody Movie movie) {

        Movie savedMovie = movieService.createMovie(movie);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertToDTO(savedMovie));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MovieDTO> updateMovie(
            @PathVariable Integer id,
            @RequestBody Movie movieDetails) {

        return movieService.updateMovie(id, movieDetails)
                .map(this::convertToDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMovie(
            @PathVariable Integer id) {

        if (movieService.deleteMovie(id)) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.notFound().build();
    }

    private MovieDTO convertToDTO(Movie movie) {

        MovieDTO dto = new MovieDTO();

        dto.setMovieId(movie.getMovieId());
        dto.setTitle(movie.getTitle());
        dto.setDescription(movie.getDescription());
        dto.setDirector(movie.getDirector());
        dto.setReleaseYear(movie.getReleaseYear());
        dto.setDuration(movie.getDuration());
        dto.setPosterUrl(movie.getPosterUrl());
        dto.setTrailerUrl(movie.getTrailerUrl());
        dto.setAverageRating(movie.getAverageRating());
        dto.setRatingCount(movie.getRatingCount());

        return dto;
    }
}