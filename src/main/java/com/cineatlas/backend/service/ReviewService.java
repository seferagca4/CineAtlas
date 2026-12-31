package com.cineatlas.backend.service;

import com.cineatlas.backend.entity.Movie;
import com.cineatlas.backend.entity.Review;
import com.cineatlas.backend.entity.User;
import com.cineatlas.backend.repository.MovieRepository;
import com.cineatlas.backend.repository.ReviewRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final MovieRepository movieRepository;
    private final UserAccessService access;
    private final EntityManager entityManager;

    public ReviewService(ReviewRepository reviewRepository,
                         MovieRepository movieRepository,
                         UserAccessService access,
                         EntityManager entityManager) {

        this.reviewRepository = reviewRepository;
        this.movieRepository = movieRepository;
        this.access = access;
        this.entityManager = entityManager;
    }

    public List<Review> getAllReviews() {
        return reviewRepository.findAll();
    }

    public Optional<Review> getReviewById(Integer id) {
        return reviewRepository.findById(id);
    }

    public List<Review> getReviewsByMovieId(Integer movieId) {
        return reviewRepository.findByMovie_MovieId(movieId);
    }

    public List<Review> getReviewsByUserId(Integer userId) {
        access.requireOwnerOrAdmin(access.currentUser(), userId);
        return reviewRepository.findByUser_UserId(userId);
    }

    public boolean existsByUserAndMovie(Integer userId, Integer movieId) {
        return reviewRepository
                .existsByUser_UserIdAndMovie_MovieId(userId, movieId);
    }

    private void validateRating(Integer rating) {
        if (rating == null || rating < 1 || rating > 10) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Puan 1 ile 10 arasinda olmalidir.");
        }
    }

    @Transactional
    public Review createReview(Integer movieId, Integer rating,
                               String comment) {

        User user = access.lockCurrentUser();

        validateRating(rating);

        if (movieId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Film ID zorunludur.");
        }

        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Film bulunamadi."));

        entityManager.lock(movie, LockModeType.PESSIMISTIC_WRITE);

        if (existsByUserAndMovie(user.getUserId(), movieId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Bu filmi daha once degerlendirdiniz.");
        }

        Review review = new Review();

        review.setUser(user);
        review.setMovie(movie);
        review.setRating(rating);
        review.setComment(comment);
        review.setCreatedAt(LocalDateTime.now());
        review.setUpdatedAt(LocalDateTime.now());

        Review savedReview = reviewRepository.saveAndFlush(review);

        updateMovieRating(movieId);

        return savedReview;
    }

    @Transactional
    public Review updateReview(Integer id, Integer rating,
                               String comment) {

        User user = access.lockCurrentUser();

        validateRating(rating);

        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Yorum bulunamadi."));

        access.requireOwner(user, review.getUser().getUserId());

        entityManager.lock(
                review.getMovie(), LockModeType.PESSIMISTIC_WRITE);

        review.setRating(rating);
        review.setComment(comment);
        review.setUpdatedAt(LocalDateTime.now());

        Review updatedReview = reviewRepository.saveAndFlush(review);

        updateMovieRating(review.getMovie().getMovieId());

        return updatedReview;
    }

    @Transactional
    public void deleteReview(Integer id) {

        User user = access.lockCurrentUser();

        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Yorum bulunamadi."));

        access.requireOwner(user, review.getUser().getUserId());

        Movie movie = review.getMovie();

        entityManager.lock(movie, LockModeType.PESSIMISTIC_WRITE);

        Integer movieId = movie.getMovieId();

        reviewRepository.delete(review);
        reviewRepository.flush();

        updateMovieRating(movieId);
    }

    private void updateMovieRating(Integer movieId) {

        entityManager.createNativeQuery("""
                UPDATE movies
                SET average_rating = COALESCE(
                    (SELECT AVG(rating)
                     FROM reviews
                     WHERE movie_id = :movieId), 0),
                    rating_count = (
                    SELECT CAST(COUNT(*) AS integer)
                    FROM reviews
                    WHERE movie_id = :movieId),
                    updated_at = CURRENT_TIMESTAMP
                WHERE movie_id = :movieId
                """)
                .setParameter("movieId", movieId)
                .executeUpdate();
    }
}