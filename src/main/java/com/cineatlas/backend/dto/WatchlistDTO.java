package com.cineatlas.backend.dto;

public class WatchlistDTO {

    private Integer watchlistId;
    private Integer userId;
    private Integer movieId;
    private Boolean isWatched;

    public WatchlistDTO() {
    }

    public WatchlistDTO(Integer watchlistId, Integer userId,
                        Integer movieId, Boolean isWatched) {
        this.watchlistId = watchlistId;
        this.userId = userId;
        this.movieId = movieId;
        this.isWatched = isWatched;
    }

    public Integer getWatchlistId() {
        return watchlistId;
    }

    public void setWatchlistId(Integer watchlistId) {
        this.watchlistId = watchlistId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getMovieId() {
        return movieId;
    }

    public void setMovieId(Integer movieId) {
        this.movieId = movieId;
    }

    public Boolean getIsWatched() {
        return isWatched;
    }

    public void setIsWatched(Boolean isWatched) {
        this.isWatched = isWatched;
    }
}