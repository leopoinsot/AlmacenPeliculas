package org.unrn.peliculas.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;
import org.unrn.peliculas.model.dto.ClienteCarritoDTO;
import org.unrn.peliculas.model.entity.Carrito;
import org.unrn.peliculas.model.entity.CatalogoProjection;
import org.unrn.peliculas.repository.CarritoRepository;
import org.unrn.peliculas.repository.CatalogoProjectionRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarritoServiceTest {

    @Mock
    private CarritoRepository carritoRepository;
    @Mock
    private CatalogoPort catalogoPort;
    @Mock
    private CatalogoProjectionRepository projectionRepository;

    private CarritoService service;

    @BeforeEach
    void setUp() {
        service = new CarritoService(carritoRepository, catalogoPort, projectionRepository);
    }

    @Test
    void agregarConsultaCatalogoYGuardaElSubjectComoPropietario() {
        PeliculaCatalogoDTO pelicula = pelicula(7L, 3, 120.0);
        when(catalogoPort.consultarPelicula(7L)).thenReturn(Optional.of(pelicula));
        when(carritoRepository.findByOwnerSubject("sub-ana")).thenReturn(Optional.empty());

        service.agregarAlCarrito("sub-ana", 7L);

        verify(carritoRepository).save(argThat(carrito ->
                carrito.ownerSubject().equals("sub-ana")
                        && carrito.cantidadesPorPelicula().equals(Map.of(7L, 1))));
    }

    @Test
    void agregarNoGuardaSiCatalogoNoEncuentraLaPelicula() {
        when(catalogoPort.consultarPelicula(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.agregarAlCarrito("sub-ana", 99L))
                .isInstanceOf(java.util.NoSuchElementException.class);

        verifyNoInteractions(carritoRepository);
    }

    @Test
    void obtenerCarritoRefrescaLaProyeccionSinCambiarLaPropiedad() {
        Carrito carrito = new Carrito("sub-ana");
        carrito.agregarPelicula(pelicula(7L, 2, 100.0));
        when(carritoRepository.findByOwnerSubject("sub-ana")).thenReturn(Optional.of(carrito));
        CatalogoProjection projection = new CatalogoProjection(7L);
        projection.aplicarPelicula("Matrix actualizada", "imagen.jpg", true, 12500L, "ARS", 1);
        projection.aplicarStock(4, 1);
        when(projectionRepository.findAllById(any())).thenReturn(List.of(projection));

        var dto = service.obtenerCarrito("sub-ana",
                new ClienteCarritoDTO(null, "Ana", "Prueba", "ana@example.com", null, List.of()));

        assertThat(dto.items()).hasSize(1);
        assertThat(dto.items().get(0).pelicula().titulo()).isEqualTo("Matrix actualizada");
        assertThat(dto.items().get(0).pelicula().precio()).isEqualTo(125.0);
        assertThat(dto.items().get(0).pelicula().stock()).isEqualTo(4);
        verifyNoInteractions(catalogoPort);
        assertThat(carrito.ownerSubject()).isEqualTo("sub-ana");
    }

    @Test
    void obtenerCarritoInexistenteCreaUnoVacioYPersisteElResultado() {
        when(carritoRepository.findByOwnerSubject("sub-nuevo")).thenReturn(Optional.empty());
        when(carritoRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        ClienteCarritoDTO cliente = new ClienteCarritoDTO(null, "Nuevo", "Cliente",
                "new@example.com", null, List.of());

        var dto = service.obtenerCarrito("sub-nuevo", cliente);

        assertThat(dto.items()).isEmpty();
        verify(carritoRepository).save(argThat(carrito ->
                carrito.ownerSubject().equals("sub-nuevo") && carrito.estaVacio()));
        verifyNoInteractions(projectionRepository);
    }

    @Test
    void totalActualizaElPrecioConLaProyeccionLocalDisponible() {
        Carrito carrito = new Carrito("sub-ana");
        carrito.agregarPelicula(pelicula(7L, 3, 100.0));
        when(carritoRepository.findByOwnerSubject("sub-ana")).thenReturn(Optional.of(carrito));
        CatalogoProjection projection = new CatalogoProjection(7L);
        projection.aplicarPelicula("Actualizada", null, true, 12500L, "ARS", 1);
        projection.aplicarStock(4, 1);
        when(projectionRepository.findAllById(any())).thenReturn(List.of(
                new CatalogoProjection(8L), projection));

        assertThat(service.sumaTotalCompra("sub-ana")).isEqualTo(125.0);
        assertThat(service.cantidadProductosDelCarrito("sub-ana")).isEqualTo(1);
    }

    @Test
    void operacionesSobreCarritoAusenteUsanSusResultadosVacios() {
        when(carritoRepository.findByOwnerSubject("sub-ausente")).thenReturn(Optional.empty());

        assertThat(service.cantidadProductosDelCarrito("sub-ausente")).isZero();
        assertThat(service.sumaTotalCompra("sub-ausente")).isZero();
        service.vaciarCarrito("sub-ausente");

        verify(carritoRepository, never()).save(any());
        verifyNoInteractions(projectionRepository);
    }

    @Test
    void eliminarItemSinCarritoFallaSinPersistir() {
        when(carritoRepository.findByOwnerSubject("sub-ausente")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.eliminarProductoDelCarrito(12L, "sub-ausente"))
                .isInstanceOf(IllegalStateException.class);

        verify(carritoRepository, never()).save(any());
    }

    @Test
    void totalYCantidadSeCalculanParaElSubjectConsultado() {
        Carrito carrito = new Carrito("sub-ana");
        carrito.agregarPelicula(pelicula(7L, 3, 120.0));
        when(carritoRepository.findByOwnerSubject("sub-ana")).thenReturn(Optional.of(carrito));
        when(projectionRepository.findAllById(any())).thenReturn(List.of());

        assertThat(service.cantidadProductosDelCarrito("sub-ana")).isEqualTo(1);
        assertThat(service.sumaTotalCompra("sub-ana")).isEqualTo(120.0);
    }

    @Test
    void eliminarItemBuscaSoloDentroDelCarritoPropio() throws ReflectiveOperationException {
        Carrito carrito = new Carrito("sub-ana");
        carrito.agregarPelicula(pelicula(7L, 3, 120.0));
        setField(carrito.items().get(0), "id", 12L);
        when(carritoRepository.findByOwnerSubject("sub-ana")).thenReturn(Optional.of(carrito));

        service.eliminarProductoDelCarrito(12L, "sub-ana");

        assertThat(carrito.estaVacio()).isTrue();
        verify(carritoRepository).save(carrito);
    }

    @Test
    void vaciarSoloModificaElCarritoDelSubject() {
        Carrito carrito = new Carrito("sub-ana");
        carrito.agregarPelicula(pelicula(7L, 3, 120.0));
        when(carritoRepository.findByOwnerSubject("sub-ana")).thenReturn(Optional.of(carrito));

        service.vaciarCarrito("sub-ana");

        assertThat(carrito.estaVacio()).isTrue();
        verify(carritoRepository).save(carrito);
    }

    private static PeliculaCatalogoDTO pelicula(Long id, int stock, double precio) {
        return new PeliculaCatalogoDTO(id, "Matrix", null, List.of(), List.of(),
                "DVD", "Accion", "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", precio, precio, stock);
    }

    private static void setField(Object target, String name, Object value) throws ReflectiveOperationException {
        var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
