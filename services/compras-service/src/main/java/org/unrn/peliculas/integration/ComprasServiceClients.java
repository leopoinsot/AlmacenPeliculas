package org.unrn.peliculas.integration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
public class ComprasServiceClients {

    private final RestClient catalogo;
    private final RestClient carrito;
    private final RestClient descuentos;

    public ComprasServiceClients(
            @Qualifier("catalogoRestClient") RestClient catalogo,
            @Qualifier("carritoRestClient") RestClient carrito,
            @Qualifier("descuentosRestClient") RestClient descuentos) {
        this.catalogo = catalogo;
        this.carrito = carrito;
        this.descuentos = descuentos;
    }

    public CartCheckoutDTO obtenerCarritoCheckout() {
        return carrito.get().uri("/carrito/checkout").retrieve().body(CartCheckoutDTO.class);
    }

    public CatalogoMovieDTO obtenerPelicula(Long peliculaId) {
        return catalogo.get().uri("/peliculas/{id}", peliculaId).retrieve().body(CatalogoMovieDTO.class);
    }

    public List<DiscountDTO> obtenerDescuentosVigentes(Collection<Long> peliculaIds) {
        return descuentos.get()
                .uri(uriBuilder -> uriBuilder.path("/descuentos/vigentes")
                        .queryParam("peliculaIds", peliculaIds.toArray())
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<DiscountDTO>>() {});
    }

    public ReservationResponse reservar(ReservationRequest request) {
        return catalogo.post().uri("/stock/reservas").body(request)
                .retrieve().body(ReservationResponse.class);
    }

    public Optional<ReservationResponse> consultarReserva(String checkoutId) {
        try {
            return Optional.ofNullable(catalogo.get()
                    .uri("/stock/reservas/{checkoutId}", checkoutId)
                    .retrieve().body(ReservationResponse.class));
        } catch (HttpClientErrorException.NotFound notFound) {
            return Optional.empty();
        }
    }

    public ReservationResponse confirmarReserva(String checkoutId) {
        return catalogo.post().uri("/stock/reservas/{checkoutId}/confirmar", checkoutId)
                .retrieve().body(ReservationResponse.class);
    }

    public ReservationResponse liberarReserva(String checkoutId) {
        return catalogo.post().uri("/stock/reservas/{checkoutId}/liberar", checkoutId)
                .retrieve().body(ReservationResponse.class);
    }

    public void vaciarCarrito() {
        carrito.delete().uri("/carrito/checkout").retrieve().toBodilessEntity();
    }
}
