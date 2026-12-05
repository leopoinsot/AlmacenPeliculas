package org.unrn.peliculas.model.dto;

import org.unrn.peliculas.model.entity.Cliente;

public record ClienteDTO(Long idCliente, String nombre, String apellido, String email) {

    public static ClienteDTO from(Cliente cliente) {
        return new ClienteDTO(cliente.id(), cliente.nombre(), cliente.apellido(), cliente.email());
    }
}
