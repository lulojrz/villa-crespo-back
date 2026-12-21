package com.villacrespo.back.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String usuario;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(nullable = false, length = 255)
    private String contrasena;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String apellido;

    @Column(name = "grupo_servicio")
    private Integer grupoServicio;

    @Column(name = "numero_telefono", length = 20)
    private String numeroTelefono;

    @Column(nullable = false, length = 50)
    private String privilegio;

    @Column(nullable = false, length = 50)
    private String asignacion = "NINGUNA";

    @Column(name = "apto_predicacion_publica", nullable = false)
    private Boolean aptoPredicacionPublica = false;

    @Column(name = "tiene_carrito", nullable = false)
    private Boolean tieneCarrito = false;

    @Column(name = "tiene_banner", nullable = false)
    private Boolean tieneBanner = false;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name="conductor",nullable = false)
    private Boolean conductor;

    // --- Métodos de compatibilidad con villa_crespo_front ---

    @JsonProperty("telefono")
    public String getTelefono() {
        return this.numeroTelefono;
    }

    @JsonProperty("telefono")
    public void setTelefono(String telefono) {
        this.numeroTelefono = telefono;
    }

    @JsonProperty("habilitacionPublica")
    public Boolean getHabilitacionPublica() {
        return this.aptoPredicacionPublica != null ? this.aptoPredicacionPublica : false;
    }

    @JsonProperty("habilitacionPublica")
    public void setHabilitacionPublica(Boolean habilitacionPublica) {
        this.aptoPredicacionPublica = habilitacionPublica != null ? habilitacionPublica : false;
    }

    @JsonProperty("carrito")
    public Boolean getCarrito() {
        return this.tieneCarrito != null ? this.tieneCarrito : false;
    }

    @JsonProperty("carrito")
    public void setCarrito(Boolean carrito) {
        this.tieneCarrito = carrito != null ? carrito : false;
    }

    @JsonProperty("banner")
    public Boolean getBanner() {
        return this.tieneBanner != null ? this.tieneBanner : false;
    }

    @JsonProperty("banner")
    public void setBanner(Boolean banner) {
        this.tieneBanner = banner != null ? banner : false;
    }

    // --- CORRECCIÓN DE GRUPO (evita conflicto Jackson entre String "Grupo X" e Integer) ---

    @JsonProperty("grupo")
    public Object getGrupo() {
        return this.grupoServicio != null ? this.grupoServicio : "";
    }

    @JsonProperty("grupo")
    public void setGrupo(Object grupo) {
        if (grupo == null) {
            this.grupoServicio = null;
            return;
        }
        String strGrupo = grupo.toString().replaceAll("[^0-9]", "").trim();
        if (strGrupo.isEmpty()) {
            this.grupoServicio = null;
        } else {
            try {
                this.grupoServicio = Integer.parseInt(strGrupo);
            } catch (Exception ignored) {
            }
        }
    }

    @JsonIgnore
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>();

        if (this.privilegio != null && !this.privilegio.isBlank()) {
            String rol = normalizarTexto(this.privilegio).replaceAll("[\\s-]+", "_");
            if (rol.equals("ANC") || rol.equals("ROLE_ANC")) {
                rol = "ROLE_ANCIANO";
            } else if (!rol.startsWith("ROLE_")) {
                rol = "ROLE_" + rol;
            }
            authorities.add(new SimpleGrantedAuthority(rol));
        }

        if (this.asignacion != null && !this.asignacion.isBlank()) {
            String asig = normalizarTexto(this.asignacion).replaceAll("[\\s-]+", "_");
            if (!asig.equals("NINGUNA") && !asig.equals("NINGUNO")) {
                authorities.add(new SimpleGrantedAuthority("ASIG_" + asig));
            }
        }

        return authorities;
    }

    private String normalizarTexto(String texto) {
        return Normalizer.normalize(texto.trim().toUpperCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }
}