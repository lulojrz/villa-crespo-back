package com.villacrespo.back.controller;

import com.villacrespo.back.dto.RevisitaDTO;
import com.villacrespo.back.model.Departamento;
import com.villacrespo.back.repository.DepartamentoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/departamentos")
public class DepartamentoController {

    private final DepartamentoRepository departamentoRepository;

    public DepartamentoController(DepartamentoRepository departamentoRepository) {
        this.departamentoRepository = departamentoRepository;
    }

    // Obtener un timbre por ID (readOnly evita snapshots de dirty-checking en RAM)
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<Departamento> obtenerPorId(@PathVariable Long id) {
        return departamentoRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Filtrar por publicador y estado (ej: revisitas de un hermano)
    @GetMapping("/publicador/{publicadorId}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<RevisitaDTO>> obtenerPorPublicadorYEstado(
            @PathVariable Long publicadorId,
            @RequestParam(defaultValue = "Revisita") String estado) {
        return ResponseEntity.ok(
                departamentoRepository.findRevisitasByPublicadorIdAndEstado(publicadorId, estado)
        );
    }

    // Agregar timbre manual (usado desde GestionEdificios.jsx)
    @PostMapping("/agregar")
    @Transactional
    public ResponseEntity<Departamento> agregar(@RequestBody Departamento departamento) {
        if (departamento.getEstado() == null || departamento.getEstado().isBlank()) {
            departamento.setEstado("No visitado");
        }
        if (departamento.getTocar() == null) {
            departamento.setTocar(true);
        }
        Departamento guardado = departamentoRepository.save(departamento);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }

    // Editar estado/datos de un timbre (usado desde PredicacionEdificios.jsx)
    @PutMapping("/editar/{id}")
    @Transactional
    public ResponseEntity<Departamento> editar(
            @PathVariable Long id,
            @RequestBody Departamento detalles) {

        Optional<Departamento> opt = departamentoRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Departamento existente = opt.get();

        if (detalles.getPiso() != null) {
            existente.setPiso(detalles.getPiso());
        }
        if (detalles.getLetra() != null) {
            existente.setLetra(detalles.getLetra());
        }
        if (detalles.getEstado() != null) {
            existente.setEstado(detalles.getEstado());
        }
        if (detalles.getTocar() != null) {
            existente.setTocar(detalles.getTocar());
        }
        if (detalles.getObservaciones() != null) {
            existente.setObservaciones(detalles.getObservaciones());
        }
        if (detalles.getHistorial() != null) {
            existente.setHistorial(detalles.getHistorial());
        }
        if (detalles.getPublicador() != null) {
            existente.setPublicador(detalles.getPublicador());
        }
        if (detalles.getEdificio() != null) {
            existente.setEdificio(detalles.getEdificio());
        }

        // Actualiza automáticamente la fecha al trabajar el timbre
        existente.setUltimaFechaTrabajada(
                LocalDateTime.now(ZoneId.of("America/Argentina/Buenos_Aires"))
        );

        return ResponseEntity.ok(departamentoRepository.save(existente));
    }

    // Borrar un timbre por ID (usado desde GestionEdificios.jsx)
    @DeleteMapping("/borrar/{id}")
    @Transactional
    public ResponseEntity<Void> borrar(@PathVariable Long id) {
        if (!departamentoRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        departamentoRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/publicador/{publicadorId}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<RevisitaDTO>> obtenerPorPublicadorYEstado(
            @PathVariable Long publicadorId,
            @RequestParam(defaultValue = "Revisita") String estado) {
        return ResponseEntity.ok(
                departamentoRepository.findRevisitasByPublicadorIdAndEstado(publicadorId, estado)
        );
    }
}