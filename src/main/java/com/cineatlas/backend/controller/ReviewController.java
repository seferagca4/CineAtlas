package com.cineatlas.backend.controller;

import com.cineatlas.backend.dto.ReviewDTO;
import com.cineatlas.backend.entity.Review;
import com.cineatlas.backend.service.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public List<ReviewDTO> getAllReviews() {
        return reviewService.getAllReviews()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReviewDTO> getReviewById(
            @PathVariable Integer id) {

        return reviewService.getReviewById(id)
                .map(this::convertToDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/movie/{movieId}")
    public List<ReviewDTO> getReviewsByMovieId(
            @PathVariable Integer movieId) {

        return reviewService.getReviewsByMovieId(movieId)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/user/{userId}")
    public List<ReviewDTO> getReviewsByUserId(
            @PathVariable Integer userId) {

        return reviewService.getReviewsByUserId(userId)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @PostMapping
    public ResponseEntity<ReviewDTO> createReview(
            @RequestBody ReviewDTO request) {

        Review review = reviewService.createReview(
                request.getMovieId(),
                request.getRating(),
                request.getComment());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(convertToDTO(review));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReviewDTO> updateReview(
            @PathVariable Integer id,
            @RequestBody ReviewDTO request) {

        Review review = reviewService.updateReview(
                id,
                request.getRating(),
                request.getComment());

        return ResponseEntity.ok(convertToDTO(review));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable Integer id) {

        reviewService.deleteReview(id);

        return ResponseEntity.noContent().build();
    }

    private ReviewDTO convertToDTO(Review review) {
        ReviewDTO dto = new ReviewDTO();

        dto.setReviewId(review.getReviewId());
        dto.setUserId(review.getUser().getUserId());
        dto.setMovieId(review.getMovie().getMovieId());
        dto.setRating(review.getRating());
        dto.setComment(review.getComment());

        return dto;
    }
}