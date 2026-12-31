package com.cineatlas.backend.controller;

import com.cineatlas.backend.dto.ActorDTO;
import com.cineatlas.backend.entity.Actor;
import com.cineatlas.backend.service.ActorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/actors")
public class ActorController {

    private final ActorService actorService;

    public ActorController(ActorService actorService) {
        this.actorService = actorService;
    }

    @GetMapping
    public List<ActorDTO> getAllActors() {
        return actorService.getAllActors()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ActorDTO> getActorById(
            @PathVariable Integer id) {

        return actorService.getActorById(id)
                .map(this::convertToDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }

    private ActorDTO convertToDTO(Actor actor) {
        return new ActorDTO(
                actor.getActorId(),
                actor.getFullName()
        );
    }
}