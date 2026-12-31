package com.villacrespo.back.controller;

import com.villacrespo.back.dto.ManzanaResumenDTO;
import com.villacrespo.back.model.Manzana;
import com.villacrespo.back.repository.ManzanaRepository;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/manzanas")
public class ManzanaController {

    private final ManzanaRepository manzanaRepository;
    private final UsuarioRepository usuarioRepository;

    public ManzanaController(ManzanaRepository manzanaRepository, UsuarioRepository usuarioRepository) {
        this.manzanaRepository = manzanaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // 1. Obtener manzanas de un territorio (liviano, con conteo de edificios)
    // GET /api/manzanas/territorio/15
    @GetMapping("/territorio/{territorioId}")
    public ResponseEntity<List<ManzanaResumenDTO>> traerPorTerritorio(@PathVariable Long territorioId) {
        return ResponseEntity.ok(manzanaRepository.findResumenByTerritorioId(territorioId));
    }

    // 2. Obtener todas las manzanas paginadas (sin cargar edificios)
    // GET /api/manzanas/traer?page=0&size=20&sort=nombre,asc
    @GetMapping("/traer")
    public Page<ManzanaResumenDTO> traerPaginado(
            @PageableDefault(size = 20, sort = "nombre", direction = Sort.Direction.ASC) Pageable pageable) {
        return manzanaRepository.findAllResumenPaginado(pageable);
    }

    // 3. Crear una manzana
    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE', 'ASIG_SERVICIO', 'ASIG_TERRITORIOS')")
    @PostMapping("/agregar")
    public ResponseEntity<Manzana> agregarManzana(@RequestBody Manzana manzana) {
        if (manzana.getCompletada() == null) {
            manzana.setCompletada(false);
        }
        Manzana guardada = manzanaRepository.save(manzana);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardada);
    }

    // 4. Editar una manzana (sin pisar su territorio ni sus edificios)
    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE', 'ASIG_SERVICIO', 'ASIG_TERRITORIOS')")
    @PutMapping("/editar/{id}")
    public ResponseEntity<Manzana> editarManzana(@PathVariable Long id, @RequestBody Manzana datos) {
        return manzanaRepository.findById(id).map(manzana -> {
            manzana.setNombre(datos.getNombre());
            manzana.setCalleNorte(datos.getCalleNorte());
            manzana.setCalleSur(datos.getCalleSur());
            manzana.setCalleEste(datos.getCalleEste());
            manzana.setCalleOeste(datos.getCalleOeste());

            if (datos.getCompletada() != null) {
                manzana.setCompletada(datos.getCompletada());
            }
            if (datos.getUltimaFechaTrabajada() != null) {
                manzana.setUltimaFechaTrabajada(datos.getUltimaFechaTrabajada());
            }
            if (datos.getTerritorio() != null && datos.getTerritorio().getId() != null) {
                manzana.setTerritorio(datos.getTerritorio());
            }

            return ResponseEntity.ok(manzanaRepository.save(manzana));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 5. Marcar manzana como completada / no completada (actualización liviana)
    @PatchMapping("/completada/{id}")
    public ResponseEntity<?> marcarCompletada(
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
                        "ASIG_SOPORTE", "ASIG_SERVICIO", "ASIG_TERRITORIOS"
                ).contains(a));

        boolean esConductor = usuarioRepository.findByUsuario(auth.getName())
                .map(u -> Boolean.TRUE.equals(u.getConductor()))
                .orElse(false);

        if (!tieneRol && !esConductor) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tenés permiso para marcar manzanas.");
        }

        Boolean completada = body.get("completada");
        if (completada == null) {
            return ResponseEntity.badRequest().body("Falta el campo 'completada'.");
        }

        return manzanaRepository.findById(id).map(manzana -> {
            manzana.setCompletada(completada);
            if (completada) {
                manzana.setUltimaFechaTrabajada(
                        LocalDateTime.now(ZoneId.of("America/Argentina/Buenos_Aires"))
                );
            }
            manzanaRepository.save(manzana);

            Map<String, Object> resp = new HashMap<>();
            resp.put("id", id);
            resp.put("completada", completada);
            resp.put("ultimaFechaTrabajada", manzana.getUltimaFechaTrabajada());
            return ResponseEntity.ok(resp);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 6. Borrar una manzana
    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE', 'ASIG_SERVICIO', 'ASIG_TERRITORIOS')")
    @DeleteMapping("/borrar/{id}")
    public ResponseEntity<Void> borrarManzana(@PathVariable Long id) {
        if (!manzanaRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        manzanaRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}