package org.unrn.peliculas.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ClienteDTO;
import org.unrn.peliculas.model.dto.CompraDTO;
import org.unrn.peliculas.model.entity.Cliente;
import org.unrn.peliculas.model.entity.Compra;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.repository.ClienteRepository;
import org.unrn.peliculas.repository.CompraRepository;
import org.unrn.peliculas.repository.PeliculaRepository;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarritoServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private CompraRepository compraRepository;

    @Mock
    private PeliculaRepository peliculaRepository;

    private CarritoService carritoService;

    @BeforeEach
    void setUp() {
        carritoService = new CarritoService();
        setField(carritoService, "clienteRepository", clienteRepository);
        setField(carritoService, "compraRepository", compraRepository);
        setField(carritoService, "peliculaRepository", peliculaRepository);
    }

    private static void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    // ---------- CP5: Agregar película al carrito ----------

    @Test
    void agregarAlCarrito_clienteYpeliculaExistentes_agregaYGuarda() {
        Long clienteId = 1L;
        Long peliculaId = 2L;
        Cliente clienteMock = mock(Cliente.class);
        Pelicula peliculaMock = mock(Pelicula.class);

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.of(clienteMock));
        when(peliculaRepository.findById(peliculaId)).thenReturn(Optional.of(peliculaMock));

        carritoService.agregarAlCarrito(clienteId, peliculaId);

        verify(clienteMock).agregarAlCarrito(peliculaMock);
        verify(clienteRepository).save(clienteMock);
    }

    @Test
    void agregarAlCarrito_clienteInexistente_lanzaNoSuchElementException() {
        Long clienteId = 99L;
        Long peliculaId = 2L;

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> carritoService.agregarAlCarrito(clienteId, peliculaId))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("No existe cliente con id " + clienteId);

        verify(peliculaRepository, never()).findById(any());
        verify(clienteRepository, never()).save(any());
    }

    @Test
    void agregarAlCarrito_peliculaInexistente_lanzaNoSuchElementException() {
        Long clienteId = 1L;
        Long peliculaId = 99L;
        Cliente clienteMock = mock(Cliente.class);

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.of(clienteMock));
        when(peliculaRepository.findById(peliculaId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> carritoService.agregarAlCarrito(clienteId, peliculaId))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("No existe película con id " + peliculaId);

        verify(clienteMock, never()).agregarAlCarrito(any());
        verify(clienteRepository, never()).save(any());
    }

    // ---------- CP6: Consulta del carrito y sus totales ----------

    @Test
    void obtenerCarrito_clienteExistente_devuelveCarritoDTO() {
        Long clienteId = 1L;
        Cliente clienteMock = mock(Cliente.class);
        CarritoDTO carritoEsperado = new CarritoDTO(
                1L, new ClienteDTO(clienteId, "Ana", "Pérez", "ana@example.com", null, List.of()), List.of());

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.of(clienteMock));
        when(clienteMock.carrito()).thenReturn(carritoEsperado);

        CarritoDTO resultado = carritoService.obtenerCarrito(clienteId);

        assertThat(resultado).isEqualTo(carritoEsperado);
    }

    @Test
    void obtenerCarrito_clienteInexistente_lanzaNoSuchElementException() {
        Long clienteId = 99L;

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> carritoService.obtenerCarrito(clienteId))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("No existe cliente con id " + clienteId);
    }

    @Test
    void cantidadProductosDelCarrito_clienteExistente_devuelveCantidad() {
        Long clienteId = 1L;
        Cliente clienteMock = mock(Cliente.class);

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.of(clienteMock));
        when(clienteMock.cantidadProductosEnCarrito()).thenReturn(3);

        int cantidad = carritoService.cantidadProductosDelCarrito(clienteId);

        assertThat(cantidad).isEqualTo(3);
    }

    @Test
    void cantidadProductosDelCarrito_clienteInexistente_lanzaNoSuchElementException() {
        Long clienteId = 99L;

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> carritoService.cantidadProductosDelCarrito(clienteId))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("No existe cliente con id " + clienteId);
    }

    @Test
    void sumaTotalCompra_clienteExistente_devuelveTotal() {
        Long clienteId = 1L;
        Cliente clienteMock = mock(Cliente.class);

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.of(clienteMock));
        when(clienteMock.sumaTotalCarrito()).thenReturn(1500.0);

        Double total = carritoService.sumaTotalCompra(clienteId);

        assertThat(total).isEqualTo(1500.0);
    }

    @Test
    void sumaTotalCompra_clienteInexistente_lanzaNoSuchElementException() {
        Long clienteId = 99L;

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> carritoService.sumaTotalCompra(clienteId))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("No existe cliente con id " + clienteId);
    }

    // ---------- CP7: Quitar producto del carrito ----------

    @Test
    void eliminarProductoDelCarrito_clienteEItemExistentes_eliminaYGuarda() {
        Long clienteId = 1L;
        Long itemId = 10L;
        Cliente clienteMock = mock(Cliente.class);

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.of(clienteMock));

        carritoService.eliminarProductoDelCarrito(itemId, clienteId);

        verify(clienteMock).quitarProductoDelCarrito(itemId);
        verify(clienteRepository).save(clienteMock);
    }

    @Test
    void eliminarProductoDelCarrito_clienteInexistente_lanzaNoSuchElementException() {
        Long clienteId = 99L;
        Long itemId = 10L;

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> carritoService.eliminarProductoDelCarrito(itemId, clienteId))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("No existe cliente con id " + clienteId);

        verify(clienteRepository, never()).save(any());
    }

    // ---------- CP8: Confirmar compra ----------

    @Test
    void realizarCompra_clienteConCarritoValido_confirmaYGuarda() {
        Long clienteId = 1L;
        Cliente clienteMock = mock(Cliente.class);
        Compra compraMock = mock(Compra.class);
        CompraDTO compraDTOEsperado = mock(CompraDTO.class);

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.of(clienteMock));
        when(clienteMock.confirmarCompra()).thenReturn(compraMock);
        when(compraMock.toDTO()).thenReturn(compraDTOEsperado);

        CompraDTO resultado = carritoService.realizarCompra(clienteId);

        assertThat(resultado).isEqualTo(compraDTOEsperado);
        verify(clienteRepository).save(clienteMock);
        verify(compraRepository).save(compraMock);
    }

    @Test
    void realizarCompra_clienteInexistente_lanzaNoSuchElementException() {
        Long clienteId = 99L;

        when(clienteRepository.findById(clienteId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> carritoService.realizarCompra(clienteId))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("No existe cliente con id " + clienteId);

        verify(compraRepository, never()).save(any());
    }
}