package org.unrn.peliculas.model.dto;

public record ClienteDTO(
        Long idCliente,
        String nombre,
        String apellido,
        String email
) {
}
