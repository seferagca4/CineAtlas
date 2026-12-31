package com.cineatlas.backend.controller;

import com.cineatlas.backend.dto.WatchlistDTO;
import com.cineatlas.backend.entity.Watchlist;
import com.cineatlas.backend.service.WatchlistService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/watchlists")
public class WatchlistController {

    private final WatchlistService watchlistService;

    public WatchlistController(WatchlistService watchlistService) {
        this.watchlistService = watchlistService;
    }

    @GetMapping
    public List<WatchlistDTO> getAllWatchlists() {
        return watchlistService.getAllWatchlists()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<WatchlistDTO> getWatchlistById(
            @PathVariable Integer id) {

        return watchlistService.getWatchlistById(id)
                .map(this::convertToDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}")
    public List<WatchlistDTO> getWatchlistByUserId(
            @PathVariable Integer userId) {

        return watchlistService.getWatchlistByUserId(userId)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/user/{userId}/watched")
    public List<WatchlistDTO> getWatchedMovies(
            @PathVariable Integer userId) {

        return watchlistService.getWatchedMovies(userId)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/user/{userId}/unwatched")
    public List<WatchlistDTO> getUnwatchedMovies(
            @PathVariable Integer userId) {

        return watchlistService.getUnwatchedMovies(userId)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @PostMapping
    public ResponseEntity<WatchlistDTO> addWatchlist(
            @RequestBody WatchlistDTO request) {

        Watchlist watchlist = watchlistService.addWatchlist(
                request.getMovieId(),
                request.getIsWatched());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(convertToDTO(watchlist));
    }

    @PutMapping("/{id}")
    public ResponseEntity<WatchlistDTO> updateWatchlist(
            @PathVariable Integer id,
            @RequestBody WatchlistDTO request) {

        Watchlist watchlist = watchlistService.updateWatchlist(
                id, request.getIsWatched());

        return ResponseEntity.ok(convertToDTO(watchlist));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWatchlist(
            @PathVariable Integer id) {

        watchlistService.deleteWatchlist(id);

        return ResponseEntity.noContent().build();
    }

    private WatchlistDTO convertToDTO(Watchlist watchlist) {
        WatchlistDTO dto = new WatchlistDTO();

        dto.setWatchlistId(watchlist.getWatchlistId());
        dto.setUserId(watchlist.getUser().getUserId());
        dto.setMovieId(watchlist.getMovie().getMovieId());
        dto.setIsWatched(watchlist.getIsWatched());

        return dto;
    }
}