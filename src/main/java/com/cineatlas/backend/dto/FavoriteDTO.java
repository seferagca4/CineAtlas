package com.cineatlas.backend.dto;

public class FavoriteDTO {

    private Integer favoriteId;
    private Integer userId;
    private Integer movieId;

    public FavoriteDTO() {
    }

    public FavoriteDTO(Integer favoriteId, Integer userId,
                       Integer movieId) {
        this.favoriteId = favoriteId;
        this.userId = userId;
        this.movieId = movieId;
    }

    public Integer getFavoriteId() {
        return favoriteId;
    }

    public void setFavoriteId(Integer favoriteId) {
        this.favoriteId = favoriteId;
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
}