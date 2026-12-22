package com.villacrespo.back.controller;

import com.villacrespo.back.model.Territorio;
import com.villacrespo.back.repository.TerritorioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/territorios")
public class TerritorioController {

    private final TerritorioRepository territorioRepository;

    public TerritorioController(TerritorioRepository territorioRepository) {
        this.territorioRepository = territorioRepository;
    }

    // 1. Obtener territorios paginados
    // Ejemplo: GET /api/territorios/traer?page=0&size=20&sort=numero,asc
    @GetMapping("/traer")
    public Page<Territorio> traerTerritorios(
            @PageableDefault(size = 20, sort = "numero", direction = Sort.Direction.ASC) Pageable pageable) {
        return territorioRepository.findAll(pageable);
    }

    // 2. Obtener un territorio por ID
    @GetMapping("/traer/{id}")
    public ResponseEntity<Territorio> traerPorId(@PathVariable Long id) {
        return territorioRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 3. Agregar un nuevo territorio
    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE', 'ASIG_TERRITORIOS')")
    @PostMapping("/agregar")
    public ResponseEntity<Territorio> agregarTerritorio(@RequestBody Territorio territorio) {
        Territorio guardado = territorioRepository.save(territorio);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }

    // 4. Editar un territorio existente
    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE', 'ASIG_TERRITORIOS')")
    @PutMapping("/editar/{id}")
    public ResponseEntity<Territorio> editarTerritorio(
            @PathVariable Long id,
            @RequestBody Territorio datos) {
        return territorioRepository.findById(id).map(territorio -> {
            // Ajustá los setters según los campos reales de tu entidad Territorio
            territorio.setNumero(datos.getNumero());
            territorio.setUltimaFechaTrabajada(datos.getUltimaFechaTrabajada());

            Territorio guardado = territorioRepository.save(territorio);
            return ResponseEntity.ok(guardado);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 5. Eliminar un territorio
    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE', 'ASIG_TERRITORIOS')")
    @DeleteMapping("/borrar/{id}")
    public ResponseEntity<Void> borrarTerritorio(@PathVariable Long id) {
        if (!territorioRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        territorioRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }





}