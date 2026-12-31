package com.cineatlas.backend.service;

import com.cineatlas.backend.entity.Favorite;
import com.cineatlas.backend.entity.Movie;
import com.cineatlas.backend.entity.User;
import com.cineatlas.backend.repository.FavoriteRepository;
import com.cineatlas.backend.repository.MovieRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final MovieRepository movieRepository;
    private final UserAccessService access;

    public FavoriteService(FavoriteRepository favoriteRepository,
                           MovieRepository movieRepository,
                           UserAccessService access) {
        this.favoriteRepository = favoriteRepository;
        this.movieRepository = movieRepository;
        this.access = access;
    }

    public List<Favorite> getAllFavorites() {
        User user = access.currentUser();

        if (access.isAdmin(user)) {
            return favoriteRepository.findAll();
        }

        return favoriteRepository.findByUser_UserId(user.getUserId());
    }

    public Optional<Favorite> getFavoriteById(Integer id) {
        User user = access.currentUser();

        return favoriteRepository.findById(id).map(favorite -> {
            access.requireOwnerOrAdmin(
                    user, favorite.getUser().getUserId());
            return favorite;
        });
    }

    public List<Favorite> getFavoritesByUserId(Integer userId) {
        access.requireOwnerOrAdmin(access.currentUser(), userId);
        return favoriteRepository.findByUser_UserId(userId);
    }

    public boolean existsByUserAndMovie(Integer userId, Integer movieId) {
        return favoriteRepository
                .existsByUser_UserIdAndMovie_MovieId(userId, movieId);
    }

    @Transactional
    public Favorite addFavorite(Integer movieId) {

        User user = access.lockCurrentUser();

        if (movieId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Film ID zorunludur.");
        }

        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Film bulunamadi."));

        if (existsByUserAndMovie(user.getUserId(), movieId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Film zaten favorilerde.");
        }

        Favorite favorite = new Favorite();

        favorite.setUser(user);
        favorite.setMovie(movie);
        favorite.setAddedAt(LocalDateTime.now());

        return favoriteRepository.save(favorite);
    }

    @Transactional
    public void deleteFavorite(Integer id) {

        User user = access.lockCurrentUser();

        Favorite favorite = favoriteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Favori bulunamadi."));

        access.requireOwner(user, favorite.getUser().getUserId());

        favoriteRepository.delete(favorite);
    }
}