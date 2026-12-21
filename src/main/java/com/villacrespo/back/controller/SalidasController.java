package com.villacrespo.back.controller;

import com.villacrespo.back.model.Disponibilidad;
import com.villacrespo.back.model.SalidaPredicacion;
import com.villacrespo.back.model.Usuario;
import com.villacrespo.back.repository.DisponibilidadRepository;
import com.villacrespo.back.repository.SalidaPredicacionRepository;
import com.villacrespo.back.repository.UsuarioRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/salidas")
public class SalidasController {

    private final DisponibilidadRepository disponibilidadRepository;
    private final UsuarioRepository usuarioRepository;
    private final SalidaPredicacionRepository salidaPredicacionRepository;

    public SalidasController(
            DisponibilidadRepository disponibilidadRepository,
            UsuarioRepository usuarioRepository, SalidaPredicacionRepository salidaPredicacionRepository) {
        this.disponibilidadRepository = disponibilidadRepository;
        this.usuarioRepository = usuarioRepository;
        this.salidaPredicacionRepository = salidaPredicacionRepository;
    }

    @GetMapping("/traer")
    public List<SalidaPredicacion> traerSalidas(){
        return salidaPredicacionRepository.findAll();
    }



    // 1. Obtener solo las disponibilidades del usuario logueado
    @PreAuthorize("hasAnyRole('ANCIANO', 'SIERVO_MINISTERIAL')")
    @GetMapping("/mis-disponibilidades")
    public ResponseEntity<List<DisponibilidadItemDTO>> obtenerMisDisponibilidades(Authentication authentication) {
        Usuario user = usuarioRepository.findByUsuarioIgnoreCase(authentication.getName())
                .orElse(null);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        List<DisponibilidadItemDTO> lista = disponibilidadRepository
                .findByUsuarioIdOrderByDiaSemanaAscHoraAsc(user.getId())
                .stream()
                .map(d -> new DisponibilidadItemDTO(d.getDiaSemana(), d.getHora()))
                .toList();

        return ResponseEntity.ok(lista);
    }

    // 2. Guardar/actualizar TODAS las disponibilidades del usuario en 1 solo request (batch)
    @PreAuthorize("hasAnyRole('ANCIANO', 'SIERVO_MINISTERIAL')")
    @Transactional
    @PutMapping("/mis-disponibilidades")
    public ResponseEntity<List<DisponibilidadItemDTO>> guardarMisDisponibilidades(
            @RequestBody List<DisponibilidadItemDTO> items,
            Authentication authentication) {

        Usuario user = usuarioRepository.findByUsuarioIgnoreCase(authentication.getName())
                .orElse(null);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        // Borra las anteriores con 1 DELETE directo
        disponibilidadRepository.deleteByUsuarioId(user.getId());

        // Evita duplicados desde el payload y guarda en lote (1 saveAll)
        List<Disponibilidad> nuevas = items.stream()
                .filter(i -> i.diaSemana() != null && !i.diaSemana().isBlank() && i.hora() != null)
                .distinct()
                .map(i -> {
                    Disponibilidad d = new Disponibilidad();
                    d.setUsuario(user);
                    d.setDiaSemana(i.diaSemana().trim().toUpperCase());
                    d.setHora(i.hora());
                    return d;
                })
                .toList();

        disponibilidadRepository.saveAll(nuevas);

        List<DisponibilidadItemDTO> respuesta = nuevas.stream()
                .map(d -> new DisponibilidadItemDTO(d.getDiaSemana(), d.getHora()))
                .toList();

        return ResponseEntity.ok(respuesta);
    }

    // 3. Consultar quiénes están disponibles en un día y hora puntuales (para armar el programa)
    @PreAuthorize("hasAnyRole('ANCIANO', 'SIERVO_MINISTERIAL')")
    @GetMapping("/disponibilidades/por-horario")
    public ResponseEntity<List<DisponibilidadRespuestaDTO>> disponiblesPorHorario(
            @RequestParam String diaSemana,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime hora) {

        List<DisponibilidadRespuestaDTO> respuesta = disponibilidadRepository
                .findByDiaYHoraConUsuario(diaSemana.trim(), hora)
                .stream()
                .map(this::toRespuestaDTO)
                .toList();

        return ResponseEntity.ok(respuesta);
    }

    // 4. Obtener todas las disponibilidades con su usuario en 1 sola query (sin N+1)
    @PreAuthorize("hasAnyRole('ANCIANO', 'SIERVO_MINISTERIAL')")
    @GetMapping("/disponibilidades/todas")
    public ResponseEntity<List<DisponibilidadRespuestaDTO>> obtenerTodas() {
        List<DisponibilidadRespuestaDTO> respuesta = disponibilidadRepository
                .findAllConUsuario()
                .stream()
                .map(this::toRespuestaDTO)
                .toList();

        return ResponseEntity.ok(respuesta);
    }

    private DisponibilidadRespuestaDTO toRespuestaDTO(Disponibilidad d) {
        Usuario u = d.getUsuario();
        String nombreCompleto = (u.getNombre() + " " + (u.getApellido() != null ? u.getApellido() : "")).trim();
        return new DisponibilidadRespuestaDTO(
                d.getId(),
                u.getId(),
                u.getUsuario(),
                nombreCompleto,
                d.getDiaSemana(),
                d.getHora()
        );
    }

    public record DisponibilidadItemDTO(String diaSemana, LocalTime hora) {}

    public record DisponibilidadRespuestaDTO(
            Long id,
            Long usuarioId,
            String usuario,
            String nombreCompleto,
            String diaSemana,
            LocalTime hora
    ) {}
}