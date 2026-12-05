package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "clientes", uniqueConstraints = {
        @UniqueConstraint(name = "uk_clientes_keycloak_subject", columnNames = "keycloak_subject")
})
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String apellido;

    @Column(nullable = false)
    private String email;

    @Column(name = "keycloak_subject", unique = true)
    private String keycloakSubject;

    protected Cliente() {
    }

    public Cliente(String nombre, String apellido, String email) {
        sincronizarPerfil(nombre, apellido, email);
    }

    public Cliente(String nombre, String apellido, String email, String keycloakSubject) {
        this(nombre, apellido, email);
        vincularIdentidadKeycloak(keycloakSubject);
    }

    public void sincronizarPerfil(String nombre, String apellido, String email) {
        this.nombre = valorObligatorio(nombre, "El nombre es obligatorio.");
        this.apellido = valorObligatorio(apellido, "El apellido es obligatorio.");
        this.email = valorObligatorio(email, "El email es obligatorio.");
    }

    public void vincularIdentidadKeycloak(String subject) {
        String subjectValidado = valorObligatorio(subject, "La identidad de Keycloak es obligatoria.");
        if (keycloakSubject != null && !keycloakSubject.equals(subjectValidado)) {
            throw new IllegalStateException("El perfil ya está vinculado a otra identidad.");
        }
        keycloakSubject = subjectValidado;
    }

    private String valorObligatorio(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    public Long id() {
        return id;
    }

    public String nombre() {
        return nombre;
    }

    public String apellido() {
        return apellido;
    }

    public String email() {
        return email;
    }

    public String keycloakSubject() {
        return keycloakSubject;
    }
}
