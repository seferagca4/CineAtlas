package com.cineatlas.backend.repository;

import com.cineatlas.backend.entity.MovieActor;
import com.cineatlas.backend.entity.MovieActorId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MovieActorRepository extends JpaRepository<MovieActor, MovieActorId> {

}