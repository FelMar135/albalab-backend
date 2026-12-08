package com.albalab.usuario.model;

import java.time.Instant;

import org.hibernate.annotations.DynamicUpdate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@DynamicUpdate
@Table(
        name = "usuarios",
        uniqueConstraints = @UniqueConstraint(name = "uk_usuarios_email", columnNames = "email")
)
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 30)
    private String role;

    @Column(name = "fecha_creacion", nullable = false)
    private Instant fechaCreacion;

    @Column(length = 80)
    private String nombre;

    @Column(name = "reset_hash", length = 64)
    private String resetHash;

    @Column(name = "reset_expira")
    private Instant resetExpira;

    @Column(name = "reset_intentos", nullable = false)
    private int resetIntentos;

    public String getResetHash() {
        return resetHash;
    }

    public Instant getResetExpira() {
        return resetExpira;
    }

    public int getResetIntentos() {
        return resetIntentos;
    }

    public void registrarIntentoRecuperacion() {
        resetIntentos++;
    }

    public void completarRecuperacion(String passwordCodificada) {
        password = passwordCodificada;
        resetHash = null;
        resetExpira = null;
        resetIntentos = 0;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    @PrePersist
    void prePersist() {
        if (role == null || role.isBlank()) {
            role = "USER";
        }
        if (fechaCreacion == null) {
            fechaCreacion = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Instant fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
