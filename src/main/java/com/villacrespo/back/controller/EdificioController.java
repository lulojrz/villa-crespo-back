package com.villacrespo.back.controller;

import com.villacrespo.back.model.Edificio;
import com.villacrespo.back.repository.EdificioRepository;
import com.villacrespo.back.repository.EdificioRepository.EdificioResumen;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/edificios")
public class EdificioController {

    private final EdificioRepository edificioRepository;

    public EdificioController(EdificioRepository edificioRepository) {
        this.edificioRepository = edificioRepository;
    }

    // Listado liviano y paginado (1 sola query, sin cargar listas de departamentos)
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<Page<EdificioResumen>> obtenerTodos(
            @RequestParam(required = false) Long manzanaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        int safeSize = Math.min(Math.max(size, 1), 100); // tope para evitar abusos de memoria
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by("direccion").ascending());
        return ResponseEntity.ok(edificioRepository.findResumen(manzanaId, pageable));
    }

    // Detalle de un edificio con sus departamentos en 1 sola query (sin N+1)
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<Edificio> obtenerPorId(@PathVariable Long id) {
        return edificioRepository.findByIdConDepartamentos(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Edificio> crearEdificio(@RequestBody Edificio edificio) {
        if (edificio.getDepartamentos() != null) {
            edificio.getDepartamentos().forEach(depto -> depto.setEdificio(edificio));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(edificioRepository.save(edificio));
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<Edificio> actualizarEdificio(
            @PathVariable Long id,
            @RequestBody Edificio detalles) {

        Optional<Edificio> optionalEdificio = edificioRepository.findById(id);
        if (optionalEdificio.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Edificio existente = optionalEdificio.get();
        existente.setDireccion(detalles.getDireccion());
        existente.setCategoria(detalles.getCategoria());
        existente.setCantidadPisos(detalles.getCantidadPisos());
        existente.setDepartamentosPorPiso(detalles.getDepartamentosPorPiso());

        if (detalles.getManzana() != null) {
            existente.setManzana(detalles.getManzana());
        }

        return ResponseEntity.ok(edificioRepository.save(existente));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> eliminarEdificio(@PathVariable Long id) {
        if (!edificioRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        edificioRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}