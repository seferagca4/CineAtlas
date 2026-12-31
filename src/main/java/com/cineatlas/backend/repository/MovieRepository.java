package com.cineatlas.backend.repository;

import com.cineatlas.backend.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovieRepository extends JpaRepository<Movie, Integer> {

    List<Movie> findByTitleContainingIgnoreCase(String title);

    List<Movie> findByDirectorContainingIgnoreCase(String director);

    List<Movie> findByReleaseYear(Integer releaseYear);

    List<Movie> findAllByOrderByAverageRatingDesc();

    List<Movie> findAllByOrderByReleaseYearDesc();

    List<Movie> findAllByOrderByRatingCountDesc();

}