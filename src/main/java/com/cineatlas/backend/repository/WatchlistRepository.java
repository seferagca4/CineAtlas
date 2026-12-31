package com.cineatlas.backend.repository;

import com.cineatlas.backend.entity.Watchlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WatchlistRepository extends JpaRepository<Watchlist, Integer> {

    List<Watchlist> findByUser_UserId(Integer userId);

    List<Watchlist> findByUser_UserIdAndIsWatched(Integer userId, Boolean isWatched);

    boolean existsByUser_UserIdAndMovie_MovieId(Integer userId, Integer movieId);

}