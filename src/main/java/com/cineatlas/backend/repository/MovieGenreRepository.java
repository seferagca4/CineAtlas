package com.cineatlas.backend.repository;

import com.cineatlas.backend.entity.MovieGenre;
import com.cineatlas.backend.entity.MovieGenreId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MovieGenreRepository extends JpaRepository<MovieGenre, MovieGenreId> {

}