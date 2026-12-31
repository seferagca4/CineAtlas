package com.cineatlas.backend.controller;

import com.cineatlas.backend.service.MovieCatalogService;
import com.cineatlas.backend.service.MovieService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movies/catalog")
public class MovieCatalogController {

    private final MovieCatalogService catalogService;
    private final MovieService movieService;

    public MovieCatalogController(MovieCatalogService catalogService, MovieService movieService) {
        this.catalogService = catalogService;
        this.movieService = movieService;
    }

    @GetMapping("/genre/{genreId}")
    public List<Integer> findByGenre(@PathVariable("genreId") Integer genreId) {
        return catalogService.findMovieIdsByGenre(genreId);
    }

    @GetMapping("/actor/{actorId}")
    public List<Integer> findByActor(@PathVariable("actorId") Integer actorId) {
        return catalogService.findMovieIdsByActor(actorId);
    }

    @GetMapping("/movie/{movieId}")
    public ResponseEntity<MovieCatalogService.MovieRelations> getMovieRelations(
            @PathVariable("movieId") Integer movieId) {
        if (movieService.getMovieById(movieId).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(catalogService.getMovieRelations(movieId));
    }
}
