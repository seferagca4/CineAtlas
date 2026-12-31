package com.cineatlas.backend.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class MovieCatalogService {

    private final JdbcTemplate jdbcTemplate;

    public MovieCatalogService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Integer> findMovieIdsByGenre(Integer genreId) {
        return jdbcTemplate.queryForList(
                "SELECT DISTINCT movie_id FROM movie_genres WHERE genre_id = ? ORDER BY movie_id",
                Integer.class, genreId);
    }

    public List<Integer> findMovieIdsByActor(Integer actorId) {
        return jdbcTemplate.queryForList(
                "SELECT DISTINCT movie_id FROM movie_actors WHERE actor_id = ? ORDER BY movie_id",
                Integer.class, actorId);
    }

    public MovieRelations getMovieRelations(Integer movieId) {
        List<Integer> genreIds = jdbcTemplate.queryForList(
                "SELECT genre_id FROM movie_genres WHERE movie_id = ? ORDER BY genre_id",
                Integer.class, movieId);

        List<CastMember> cast = jdbcTemplate.query(
                "SELECT actor_id, character_name FROM movie_actors WHERE movie_id = ? ORDER BY actor_id",
                (rs, rowNum) -> new CastMember(
                        rs.getInt("actor_id"),
                        rs.getString("character_name")), movieId);

        return new MovieRelations(genreIds, cast);
    }

    public record CastMember(Integer actorId, String characterName) {}

    public record MovieRelations(List<Integer> genreIds, List<CastMember> cast) {}
}
