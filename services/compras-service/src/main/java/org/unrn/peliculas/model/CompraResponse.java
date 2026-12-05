package org.unrn.peliculas.model;

import java.time.LocalDateTime;
import java.util.List;

public record CompraResponse(
        String idCompra,
        LocalDateTime fecha,
        Double total,
        Double descuentoAplicado,
        ClienteResponse cliente,
        List<DetalleCompraResponse> detalles,
        String estado,
        String moneda,
        long subtotalMinor,
        long descuentoAplicadoMinor,
        long totalFinalMinor
) {
    public record ClienteResponse(
            Long idCliente,
            String nombre,
            String apellido,
            String email,
            Object carrito,
            List<Object> compras
    ) {
    }

    public record DetalleCompraResponse(
            String idDetalleCompra,
            PeliculaResponse pelicula,
            int cantidad,
            Double precioUnitario
    ) {
    }

    public record PeliculaResponse(
            Long idPelicula,
            String titulo,
            java.time.LocalDate fechaSalida,
            List<PersonResponse> actores,
            List<PersonResponse> directores,
            String formato,
            String genero,
            String sinopsis,
            String condicion,
            String imagenChica,
            String imagenGrande,
            Double precio,
            Double precioUnitarioConDescuento,
            int stock
    ) {
    }

    public record PersonResponse(Long id, String nombre) {
    }
}
