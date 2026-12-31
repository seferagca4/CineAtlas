package com.cineatlas.backend.service;

import com.cineatlas.backend.entity.Actor;
import com.cineatlas.backend.repository.ActorRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ActorService {

    private final ActorRepository actorRepository;

    public ActorService(ActorRepository actorRepository) {
        this.actorRepository = actorRepository;
    }

    public List<Actor> getAllActors() {
        return actorRepository.findAll();
    }

    public Optional<Actor> getActorById(Integer id) {
        return actorRepository.findById(id);
    }
}