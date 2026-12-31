package com.cineatlas.backend.service;

import com.cineatlas.backend.entity.Movie;
import com.cineatlas.backend.entity.User;
import com.cineatlas.backend.entity.Watchlist;
import com.cineatlas.backend.repository.MovieRepository;
import com.cineatlas.backend.repository.WatchlistRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final MovieRepository movieRepository;
    private final UserAccessService access;

    public WatchlistService(WatchlistRepository watchlistRepository,
                            MovieRepository movieRepository,
                            UserAccessService access) {
        this.watchlistRepository = watchlistRepository;
        this.movieRepository = movieRepository;
        this.access = access;
    }

    public List<Watchlist> getAllWatchlists() {

        User user = access.currentUser();

        if (access.isAdmin(user)) {
            return watchlistRepository.findAll();
        }

        return watchlistRepository.findByUser_UserId(user.getUserId());
    }

    public Optional<Watchlist> getWatchlistById(Integer id) {

        User user = access.currentUser();

        return watchlistRepository.findById(id).map(watchlist -> {
            access.requireOwnerOrAdmin(
                    user, watchlist.getUser().getUserId());
            return watchlist;
        });
    }

    public List<Watchlist> getWatchlistByUserId(Integer userId) {
        access.requireOwnerOrAdmin(access.currentUser(), userId);
        return watchlistRepository.findByUser_UserId(userId);
    }

    public List<Watchlist> getWatchedMovies(Integer userId) {
        access.requireOwnerOrAdmin(access.currentUser(), userId);
        return watchlistRepository
                .findByUser_UserIdAndIsWatched(userId, true);
    }

    public List<Watchlist> getUnwatchedMovies(Integer userId) {
        access.requireOwnerOrAdmin(access.currentUser(), userId);
        return watchlistRepository
                .findByUser_UserIdAndIsWatched(userId, false);
    }

    public boolean existsByUserAndMovie(Integer userId, Integer movieId) {
        return watchlistRepository
                .existsByUser_UserIdAndMovie_MovieId(userId, movieId);
    }

    @Transactional
    public Watchlist addWatchlist(Integer movieId, Boolean isWatched) {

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
                    HttpStatus.CONFLICT, "Film zaten listenizde.");
        }

        Watchlist watchlist = new Watchlist();

        watchlist.setUser(user);
        watchlist.setMovie(movie);
        watchlist.setIsWatched(Boolean.TRUE.equals(isWatched));
        watchlist.setAddedAt(LocalDateTime.now());

        return watchlistRepository.save(watchlist);
    }

    @Transactional
    public Watchlist updateWatchlist(Integer id, Boolean isWatched) {

        User user = access.lockCurrentUser();

        if (isWatched == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Izlenme durumu zorunludur.");
        }

        Watchlist watchlist = watchlistRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Liste kaydi bulunamadi."));

        access.requireOwner(user, watchlist.getUser().getUserId());

        watchlist.setIsWatched(isWatched);

        return watchlistRepository.save(watchlist);
    }

    @Transactional
    public void deleteWatchlist(Integer id) {

        User user = access.lockCurrentUser();

        Watchlist watchlist = watchlistRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Liste kaydi bulunamadi."));

        access.requireOwner(user, watchlist.getUser().getUserId());

        watchlistRepository.delete(watchlist);
    }
}