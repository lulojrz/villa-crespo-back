package com.villacrespo.back.controller;

import com.villacrespo.back.model.Numero;
import com.villacrespo.back.model.Usuario;
import com.villacrespo.back.repository.NumeroRepository;
import com.villacrespo.back.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("api")
public class NumeroController {

    private final NumeroRepository numeroRepository;
    private final UsuarioRepository usuarioRepository;

    public NumeroController(NumeroRepository numeroRepository, UsuarioRepository usuarioRepository) {
        this.numeroRepository = numeroRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Mantenido por compatibilidad con vistas actuales que aún no paginan
    @GetMapping("/numeros")
    public List<Numero> traerNumeros() {
        return numeroRepository.findAll();
    }

    @GetMapping("/numeros/paginado")
    public Page<Numero> traerNumerosPaginados(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) String territorio,
            @RequestParam(required = false) Boolean contesta,
            @RequestParam(required = false) Boolean tocar,
            @RequestParam(required = false) String ultUsuario,
            @RequestParam(defaultValue = "ultimaFecha") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize, sort);

        return numeroRepository.buscarPaginado(
                busqueda, territorio, contesta, tocar, ultUsuario, pageable
        );
    }

    @PutMapping("/editar/{id}")
    public ResponseEntity<Numero> editarNumero(@RequestBody Numero numeroAEditar, @PathVariable Long id) {
        return numeroRepository.findById(id).map(numeroExistente -> {
            numeroExistente.setContesta(numeroAEditar.getContesta());
            numeroExistente.setDireccion(numeroAEditar.getDireccion());
            numeroExistente.setTerritorio(numeroAEditar.getTerritorio());
            numeroExistente.setEdificio(numeroAEditar.getEdificio());
            numeroExistente.setNumero(numeroAEditar.getNumero());
            numeroExistente.setTocar(numeroAEditar.getTocar());

            // Evita violar nullable = false en ultima_fecha
            numeroExistente.setUltimaFecha(
                    numeroAEditar.getUltimaFecha() != null
                            ? numeroAEditar.getUltimaFecha()
                            : LocalDateTime.now()
            );

            // Manejo de ultUsuario
            if (numeroAEditar.getUltUsuario() != null && numeroAEditar.getUltUsuario().getUsuario() != null) {
                Optional<Usuario> userCompleto = usuarioRepository.findByUsuarioIgnoreCase(
                        numeroAEditar.getUltUsuario().getUsuario()
                );
                userCompleto.ifPresent(numeroExistente::setUltUsuario);
            } else {
                numeroExistente.setUltUsuario(null);
            }

            Numero guardado = numeroRepository.save(numeroExistente);
            return ResponseEntity.ok(guardado);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/borrar/{id}")
    public ResponseEntity<?> borrarNumero(@PathVariable Long id) {
        if (numeroRepository.existsById(id)) {
            numeroRepository.deleteById(id);
            return ResponseEntity.ok("Eliminado exitosamente");
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("No se pudo encontrar el número para borrar");
    }

    @PostMapping("/agregar")
    public ResponseEntity<Numero> agregarNumero(@RequestBody Numero numero) {
        if (numero == null) {
            return ResponseEntity.badRequest().build();
        }
        if (numero.getUltimaFecha() == null) {
            numero.setUltimaFecha(LocalDateTime.now());
        }
        if (numero.getUltUsuario() != null && numero.getUltUsuario().getUsuario() != null) {
            usuarioRepository.findByUsuarioIgnoreCase(numero.getUltUsuario().getUsuario())
                    .ifPresent(numero::setUltUsuario);
        } else {
            numero.setUltUsuario(null);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(numeroRepository.save(numero));
    }
    @PutMapping("/reiniciar-contesta")
    public ResponseEntity<?> reiniciarContesta(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return ResponseEntity.badRequest().body("No se enviaron IDs.");
        }
        int actualizados = numeroRepository.reiniciarContestaPorIds(ids);
        return ResponseEntity.ok(Map.of("actualizados", actualizados));
    }
}