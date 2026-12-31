package com.cineatlas.backend.controller;

import com.cineatlas.backend.dto.RoleDTO;
import com.cineatlas.backend.entity.Role;
import com.cineatlas.backend.service.RoleService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    public List<RoleDTO> getAllRoles() {
        return roleService.getAllRoles()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoleDTO> getRoleById(
            @PathVariable Integer id) {

        return roleService.getRoleById(id)
                .map(this::convertToDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }

    private RoleDTO convertToDTO(Role role) {
        return new RoleDTO(
                role.getRoleId(),
                role.getRoleName()
        );
    }
}