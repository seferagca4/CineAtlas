
package com.cineatlas.backend.service;

import com.cineatlas.backend.entity.Movie;
import com.cineatlas.backend.repository.MovieRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class MovieService {

    private final MovieRepository movieRepository;

    public MovieService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    public List<Movie> getAllMovies() {
        return movieRepository.findAll();
    }

    public Optional<Movie> getMovieById(Integer id) {
        return movieRepository.findById(id);
    }

    public List<Movie> searchMoviesByTitle(String title) {
        return movieRepository.findByTitleContainingIgnoreCase(title);
    }

    public List<Movie> searchMoviesByDirector(String director) {
        return movieRepository.findByDirectorContainingIgnoreCase(director);
    }

    public List<Movie> getMoviesByReleaseYear(Integer year) {
        return movieRepository.findByReleaseYear(year);
    }

    public List<Movie> getTopRatedMovies() {
        return movieRepository.findAllByOrderByAverageRatingDesc();
    }

    public List<Movie> getLatestMovies() {
        return movieRepository.findAllByOrderByReleaseYearDesc();
    }

    public List<Movie> getPopularMovies() {
        return movieRepository.findAllByOrderByRatingCountDesc();
    }

    // Yeni film ekleme
    public Movie createMovie(Movie movie) {

        movie.setMovieId(null);
        movie.setAverageRating(BigDecimal.ZERO);
        movie.setRatingCount(0);
        movie.setCreatedAt(LocalDateTime.now());
        movie.setUpdatedAt(LocalDateTime.now());

        return movieRepository.save(movie);
    }

    // Film güncelleme
    public Optional<Movie> updateMovie(Integer id, Movie movieDetails) {

        return movieRepository.findById(id).map(movie -> {

            movie.setTitle(movieDetails.getTitle());
            movie.setDescription(movieDetails.getDescription());
            movie.setDirector(movieDetails.getDirector());
            movie.setReleaseYear(movieDetails.getReleaseYear());
            movie.setDuration(movieDetails.getDuration());
            movie.setPosterUrl(movieDetails.getPosterUrl());
            movie.setTrailerUrl(movieDetails.getTrailerUrl());
            movie.setUpdatedAt(LocalDateTime.now());

            return movieRepository.save(movie);
        });
    }

    // Film silme
    public boolean deleteMovie(Integer id) {

        if (!movieRepository.existsById(id)) {
            return false;
        }

        movieRepository.deleteById(id);
        return true;
    }
}
