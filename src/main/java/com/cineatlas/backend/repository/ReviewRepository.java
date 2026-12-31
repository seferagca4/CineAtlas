package com.cineatlas.backend.repository;

import com.cineatlas.backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Integer> {

    List<Review> findByMovie_MovieId(Integer movieId);

    List<Review> findByUser_UserId(Integer userId);

    boolean existsByUser_UserIdAndMovie_MovieId(Integer userId, Integer movieId);

}