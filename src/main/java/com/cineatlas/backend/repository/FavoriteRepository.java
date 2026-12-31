package com.cineatlas.backend.repository;

import com.cineatlas.backend.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, Integer> {

    List<Favorite> findByUser_UserId(Integer userId);

    boolean existsByUser_UserIdAndMovie_MovieId(Integer userId, Integer movieId);

    void deleteByUser_UserIdAndMovie_MovieId(Integer userId, Integer movieId);

}