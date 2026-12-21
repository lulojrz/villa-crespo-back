package com.villacrespo.back.controller;

import com.villacrespo.back.dto.ConductoresDTO;
import com.villacrespo.back.dto.UsuarioPublicaDTO;
import com.villacrespo.back.model.Usuario;
import com.villacrespo.back.model.cambiarContrasenaDTO;
import com.villacrespo.back.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("usuarios")
public class UsuarioController {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping
    public List<Usuario> traerUsuarios() {
        return usuarioRepository.findAll(Sort.by(Sort.Direction.ASC, "apellido", "nombre"));
    }

    @GetMapping("/paginado")
    public Page<Usuario> traerUsuariosPaginados(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) Boolean carrito,
            @RequestParam(required = false) Boolean banner,
            @RequestParam(required = false) String rol,
            @RequestParam(required = false) Integer grupo
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "apellido", "nombre"));
        return usuarioRepository.buscarPaginado(busqueda, carrito, banner, rol, grupo, pageable);
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE')")
    @PutMapping("editar/{id}")
    public ResponseEntity<?> editarUsuario(@RequestBody Usuario usuario_a_editar, @PathVariable Long id) {
        return usuarioRepository.findById(id).map(usuario -> {
            if (usuario_a_editar.getUsuario() != null && !usuario_a_editar.getUsuario().trim().isEmpty()) {
                usuario.setUsuario(usuario_a_editar.getUsuario().trim());
            }
            if (usuario_a_editar.getNombre() != null) {
                usuario.setNombre(usuario_a_editar.getNombre().trim());
            }
            if (usuario_a_editar.getApellido() != null) {
                usuario.setApellido(usuario_a_editar.getApellido().trim());
            }
            if (usuario_a_editar.getPrivilegio() != null && !usuario_a_editar.getPrivilegio().trim().isEmpty()) {
                usuario.setPrivilegio(usuario_a_editar.getPrivilegio().trim());
            }
            if (usuario_a_editar.getAsignacion() != null) {
                String asig = usuario_a_editar.getAsignacion().trim();
                usuario.setAsignacion(asig.isEmpty() ? "NINGUNA" : asig);
            }
            if (usuario_a_editar.getNumeroTelefono() != null) {
                usuario.setNumeroTelefono(usuario_a_editar.getNumeroTelefono().trim());
            }
            if (usuario_a_editar.getAptoPredicacionPublica() != null) {
                usuario.setAptoPredicacionPublica(usuario_a_editar.getAptoPredicacionPublica());
            }
            if (usuario_a_editar.getTieneCarrito() != null) {
                usuario.setTieneCarrito(usuario_a_editar.getTieneCarrito());
            }
            if (usuario_a_editar.getTieneBanner() != null) {
                usuario.setTieneBanner(usuario_a_editar.getTieneBanner());
            }
            usuario.setGrupoServicio(usuario_a_editar.getGrupoServicio());

            if (usuario_a_editar.getActivo() != null) {
                usuario.setActivo(usuario_a_editar.getActivo());
            }
            if (usuario_a_editar.getContrasena() != null && !usuario_a_editar.getContrasena().trim().isEmpty()) {
                usuario.setContrasena(passwordEncoder.encode(usuario_a_editar.getContrasena().trim()));
            }
            if (usuario_a_editar.getConductor() != null) {
                usuario.setConductor(usuario_a_editar.getConductor());
            }

            Usuario guardado = usuarioRepository.save(usuario);
            return ResponseEntity.ok(guardado);
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE')")
    @PostMapping("/crear")
    public ResponseEntity<?> crearUsuario(@RequestBody Usuario usuario_nuevo) {
        if (usuario_nuevo == null || usuario_nuevo.getUsuario() == null || usuario_nuevo.getUsuario().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("El nombre de usuario es requerido.");
        }

        usuario_nuevo.setUsuario(usuario_nuevo.getUsuario().trim());

        if (usuario_nuevo.getPrivilegio() == null || usuario_nuevo.getPrivilegio().trim().isEmpty()) {
            usuario_nuevo.setPrivilegio("PUBLICADOR");
        }
        if (usuario_nuevo.getAsignacion() == null || usuario_nuevo.getAsignacion().trim().isEmpty()) {
            usuario_nuevo.setAsignacion("NINGUNA");
        }
        if (usuario_nuevo.getActivo() == null) {
            usuario_nuevo.setActivo(true);
        }
        if (usuario_nuevo.getAptoPredicacionPublica() == null) {
            usuario_nuevo.setAptoPredicacionPublica(false);
        }
        if (usuario_nuevo.getTieneCarrito() == null) {
            usuario_nuevo.setTieneCarrito(false);
        }
        if (usuario_nuevo.getTieneBanner() == null) {
            usuario_nuevo.setTieneBanner(false);
        }

        String rawPassword = usuario_nuevo.getContrasena();
        if (rawPassword == null || rawPassword.trim().isEmpty()) {
            rawPassword = "prueba123";
        }
        usuario_nuevo.setContrasena(passwordEncoder.encode(rawPassword.trim()));

        Usuario guardado = usuarioRepository.save(usuario_nuevo);
        return ResponseEntity.ok(guardado);
    }

    @PutMapping("cambiar-contrasena")
    public ResponseEntity<String> cambiarContrasena(
            @RequestBody cambiarContrasenaDTO datos,
            Authentication authentication) {

        if (datos == null || datos.getContrasenaActual() == null || datos.getNuevaContrasena() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Datos incompletos");
        }

        String usernameToken = authentication.getName();
        Optional<Usuario> usuarioOptional = usuarioRepository.findByUsuarioIgnoreCase(usernameToken);
        if (usuarioOptional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Usuario no encontrado");
        }

        Usuario usuario = usuarioOptional.get();

        boolean match = passwordEncoder.matches(datos.getContrasenaActual(), usuario.getContrasena());
        if (!match) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Contraseña actual incorrecta");
        }

        usuario.setContrasena(passwordEncoder.encode(datos.getNuevaContrasena().trim()));
        usuarioRepository.save(usuario);

        return ResponseEntity.ok("correcto");
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ANCIANO', 'ROLE_ANC', 'ROLE_SIERVO_MINISTERIAL', 'ASIG_SOPORTE')")
    @DeleteMapping("borrar/{id}")
    public ResponseEntity<?> borrarUsuario(@PathVariable Long id) {
        Optional<Usuario> usuarioEliminado = usuarioRepository.findById(id);
        if (usuarioEliminado.isPresent()) {
            usuarioRepository.deleteById(id);
            return ResponseEntity.ok(usuarioEliminado.get());
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("mi-inventario")
    public ResponseEntity<?> actualizarMiInventario(
            @RequestBody java.util.Map<String, Boolean> datos,
            Authentication authentication) {

        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("No autenticado");
        }

        Optional<Usuario> usuarioOptional = usuarioRepository.findByUsuarioIgnoreCase(authentication.getName());
        if (usuarioOptional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Usuario no encontrado");
        }

        Usuario usuario = usuarioOptional.get();
        if (datos.containsKey("carrito") && datos.get("carrito") != null) {
            usuario.setTieneCarrito(datos.get("carrito"));
        }
        if (datos.containsKey("banner") && datos.get("banner") != null) {
            usuario.setTieneBanner(datos.get("banner"));
        }

        Usuario guardado = usuarioRepository.save(usuario);
        return ResponseEntity.ok(guardado);
    }

    @GetMapping("/habilitados-publica")
    public ResponseEntity<List<UsuarioPublicaDTO>> obtenerHabilitadosPublica() {
        return ResponseEntity.ok(usuarioRepository.findHabilitadosPublica());
    }
    @GetMapping("/conductores")
    public ResponseEntity<List<ConductoresDTO>> traerConductores(){
        return ResponseEntity.ok(usuarioRepository.findConductores());

    }



}