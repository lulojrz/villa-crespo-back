package com.villacrespo.back.controller;

import com.villacrespo.back.model.Territorio;
import com.villacrespo.back.repository.TerritorioRepository;
import com.villacrespo.back.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/territorios")
public class TerritorioController {

    private final TerritorioRepository territorioRepository;
    private final UsuarioRepository usuarioRepository;

    public TerritorioController(TerritorioRepository territorioRepository,UsuarioRepository usuarioRepository) {
        this.territorioRepository = territorioRepository;
        this.usuarioRepository = usuarioRepository;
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



    // 4. Editar un territorio existente
    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE', 'ASIG_TERRITORIOS')")
    @PutMapping("/editar/{id}")
    public ResponseEntity<Territorio> editarTerritorio(
            @PathVariable Long id,
            @RequestBody Territorio datos) {
        return territorioRepository.findById(id).map(territorio -> {
            if (datos.getNumero() != null) {
                territorio.setNumero(datos.getNumero());
            }
            if (datos.getCompletado() != null) {
                territorio.setCompletado(datos.getCompletado());
            }
            if (datos.getUltimaFechaTrabajada() != null) {
                territorio.setUltimaFechaTrabajada(datos.getUltimaFechaTrabajada());
            }

            // Registrar (o desasignar) hermano asignado
            if (datos.getAsignadoA() != null && datos.getAsignadoA().getId() != null) {
                usuarioRepository.findById(datos.getAsignadoA().getId())
                        .ifPresent(territorio::setAsignadoA);
            } else if (datos.getAsignadoA() == null) {
                territorio.setAsignadoA(null);
            }

            Territorio guardado = territorioRepository.save(territorio);
            return ResponseEntity.ok(guardado);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 6. Marcar territorio como completado / pendiente (actualización liviana)
    // 6. Marcar territorio como completado / pendiente (permite roles o conductor = true)
    @PatchMapping("/completado/{id}")
    public ResponseEntity<?> marcarCompletado(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body,
            Authentication auth) {

        if (auth == null || !auth.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        boolean tieneRol = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> Set.of(
                        "ROLE_ANCIANO", "ROLE_ANC", "ROLE_SIERVO_MINISTERIAL",
                        "ASIG_SOPORTE", "ASIG_TERRITORIOS"
                ).contains(a));

        boolean esConductor = usuarioRepository.findByUsuario(auth.getName())
                .map(u -> Boolean.TRUE.equals(u.getConductor()))
                .orElse(false);

        if (!tieneRol && !esConductor) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tenés permiso para marcar territorios.");
        }

        Boolean completado = body.get("completado");
        if (completado == null) {
            return ResponseEntity.badRequest().body("Falta el campo 'completado'.");
        }

        return territorioRepository.findById(id).map(territorio -> {
            territorio.setCompletado(completado);

            if (Boolean.TRUE.equals(completado)) {
                LocalDateTime ahora = LocalDateTime.now(ZoneId.of("America/Argentina/Buenos_Aires"));
                territorio.setUltimaFechaTrabajada(ahora);

                if (territorio.getFechasTrabajado() == null) {
                    territorio.setFechasTrabajado(new ArrayList<>());
                }
                territorio.getFechasTrabajado().add(ahora);
            }

            territorioRepository.save(territorio);

            Map<String, Object> resp = new HashMap<>();
            resp.put("id", id);
            resp.put("completado", completado);
            resp.put("ultimaFechaTrabajada", territorio.getUltimaFechaTrabajada());
            return ResponseEntity.ok(resp);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 7. Asignar o desasignar un hermano a un territorio (actualización liviana)
    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE', 'ASIG_TERRITORIOS')")
    @PatchMapping("/asignar/{id}")
    public ResponseEntity<?> asignarTerritorio(
            @PathVariable Long id,
            @RequestBody Map<String, Long> body) {

        Long usuarioId = body.get("usuarioId");

        return territorioRepository.findById(id).map(territorio -> {
            if (usuarioId == null) {
                territorio.setAsignadoA(null);
            } else {
                var usuarioOpt = usuarioRepository.findById(usuarioId);
                if (usuarioOpt.isEmpty()) {
                    return ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body("No se encontró el usuario con id " + usuarioId);
                }
                territorio.setAsignadoA(usuarioOpt.get());
            }

            territorioRepository.save(territorio);

            Map<String, Object> resp = new HashMap<>();
            resp.put("id", territorio.getId());
            resp.put("asignadoA", territorio.getAsignadoA());
            return ResponseEntity.ok(resp);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }



}