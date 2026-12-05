import { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';

import { useCarrito } from '../componentes/CarritoContext.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

import {
    obtenerCarrito,
    eliminarProductoDelCarrito,
    obtenerSumaTotal,
    obtenerCantidadProductos,
    realizarCompra
} from '../services/CarritoServices.js';
import { obtenerDescuentosVigentes } from '../services/DescuentosServices.js';
import { calcularImporteDescuento, calcularPrecioConDescuento } from '../utils/calculosDescuento.js';

import '../styles/CarritoDeCompras.css';

export default function CarritoDeCompras() {
    const navigate = useNavigate();
    const { setCantidadItems } = useCarrito();
    const { tienePermiso } = useAuth();

    const [carrito, setCarrito] = useState(null);
    const [total, setTotal] = useState(0);
    const [descuentoEstimado, setDescuentoEstimado] = useState(0);
    const [descuentosPorPelicula, setDescuentosPorPelicula] = useState(new Map());
    const [errorDescuento, setErrorDescuento] = useState(null);
    const [cantidadTotal, setCantidadTotal] = useState(0);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(null);
    const [eliminando, setEliminando] = useState(null);
    const [comprando, setComprando] = useState(false);

    // Cargar los datos del carrito.
    const cargarDatosCarrito = useCallback(async () => {
        try {
            setCargando(true);
            setError(null);

            const [
                datosCarrito,
                sumaTotal,
                cantidad
            ] = await Promise.all([
                obtenerCarrito(),
                obtenerSumaTotal(),
                obtenerCantidadProductos()
            ]);

            const cantidadActual = Number(cantidad) || 0;
            const items = datosCarrito?.items || [];
            const peliculaIds = [...new Set(items
                .map((item) => item.pelicula?.idPelicula ?? item.pelicula?.id)
                .filter((id) => id != null)
                .map(Number))];
            let descuentosVigentes = [];
            setErrorDescuento(null);
            if (peliculaIds.length > 0) {
                try {
                    descuentosVigentes = await obtenerDescuentosVigentes(peliculaIds);
                } catch (err) {
                    setErrorDescuento(
                        err.message || 'No se pudo estimar el descuento de tu carrito.'
                    );
                }
            }

            const descuentosPorPelicula = new Map();
            (Array.isArray(descuentosVigentes) ? descuentosVigentes : []).forEach((descuento) => {
                const porcentaje = Number(descuento.porcentaje);
                if (descuento.peliculaId != null && Number.isFinite(porcentaje)
                        && porcentaje > 0 && porcentaje <= 100) {
                    descuentosPorPelicula.set(Number(descuento.peliculaId), descuento);
                }
            });
            let descuentoPeliculas = 0;
            items.forEach((item) => {
                const pelicula = item.pelicula || {};
                const id = Number(pelicula.idPelicula ?? pelicula.id);
                const precio = Math.max(0, Number(item.precioUnitario ?? pelicula.precio) || 0);
                const cantidadItem = Math.max(1, Number(item.cantidad) || 1);
                const descuento = descuentosPorPelicula.get(id);
                if (descuento) {
                    descuentoPeliculas += calcularImporteDescuento(
                        precio * cantidadItem,
                        descuento.porcentaje
                    );
                }
            });
            const subtotalActual = Math.max(0, Number(sumaTotal) || 0);
            const descuentoTotal = Math.min(
                subtotalActual,
                Math.round(descuentoPeliculas * 100) / 100
            );

            setCarrito(datosCarrito);
            setTotal(subtotalActual);
            setDescuentoEstimado(descuentoTotal);
            setDescuentosPorPelicula(descuentosPorPelicula);
            setCantidadTotal(cantidadActual);
            setCantidadItems(cantidadActual);

        } catch (err) {
            console.error('Error al cargar el carrito:', err);
            setError(err.message || 'No se pudo cargar el carrito.');

        } finally {
            setCargando(false);
        }
    }, [setCantidadItems]);

    useEffect(() => {
        let activo = true;
        Promise.resolve().then(() => {
            if (activo) return cargarDatosCarrito();
            return undefined;
        });
        return () => {
            activo = false;
        };
    }, [cargarDatosCarrito]);

    // Eliminar únicamente un ítem del carrito.
    const manejarEliminarItem = async (idItemCarrito) => {
        if (idItemCarrito == null || idItemCarrito === '') {
            console.error('Identificador del ítem no válido.');
            setError('No se encontró el identificador del ítem del carrito.');
            return;
        }

        try {
            setEliminando(idItemCarrito);
            setError(null);

            await eliminarProductoDelCarrito(idItemCarrito);

            await cargarDatosCarrito();

        } catch (err) {
            console.error('Error al eliminar el ítem del carrito:', err);
            setError(err.message || 'No se pudo eliminar el ítem.');

        } finally {
            setEliminando(null);
        }
    };

    // Realizar la compra.
    const manejarRealizarCompra = async () => {
        if (comprando || cantidadTotal === 0) return;

        try {
            setComprando(true);
            setError(null);

            await realizarCompra();

            setCarrito({ items: [] });
            setTotal(0);
            setDescuentoEstimado(0);
            setDescuentosPorPelicula(new Map());
            setCantidadTotal(0);
            setCantidadItems(0);

            alert(
                '¡Compra realizada con éxito! Se ha generado tu registro de compra.'
            );

        } catch (err) {
            console.error('Error al realizar la compra:', err);
            alert('Error al realizar la compra: ' + err.message);

        } finally {
            setComprando(false);
        }
    };

    if (cargando) {
        return (
            <main className="carrito-page">
                <p>Cargando carrito...</p>
            </main>
        );
    }

    if (error) {
        return (
            <main className="carrito-page">
                <p className="error">Error: {error}</p>

                <button onClick={cargarDatosCarrito}>
                    Reintentar
                </button>
            </main>
        );
    }

    const items = carrito?.items || [];
    const estaVacio = items.length === 0;

    return (
        <main className="carrito-page">

            <div className="carrito-header-principal">
                <h1>Carrito de compras</h1>

                <p>
                    {cantidadTotal} productos en tu carrito
                </p>
            </div>

            {errorDescuento && (
                <p className="error" role="alert">
                    No se pudo calcular el descuento estimado: {errorDescuento}
                </p>
            )}

            {estaVacio ? (

                <div className="carrito-vacio-card">
                    <div className="icono-vacio">🎬</div>

                    <h2>
                        Todavía no elegiste tu película.
                    </h2>

                    <p>
                        Tu carrito está vacío, pero hay muchas historias esperándote.
                    </p>

                    <button
                        className="btn-explorar"
                        onClick={() => navigate('/')}
                    >
                        Explorar catálogo
                    </button>
                </div>

            ) : (

                <div className="carrito-contenido-grid">

                    <div className="carrito-lista-items">

                        {items.map((item, index) => {

                            const pelicula = item.pelicula;

                            const imagen =
                                pelicula?.imagenChica ||
                                pelicula?.imagenGrande;

                            const precioOriginal = Number(
                                item.precioUnitario ??
                                pelicula?.precio ??
                                0
                            );
                            const idPelicula = Number(pelicula?.idPelicula ?? pelicula?.id);
                            const descuento = descuentosPorPelicula.get(idPelicula);
                            const precioConDescuento = descuento
                                ? calcularPrecioConDescuento(precioOriginal, descuento.porcentaje)
                                : precioOriginal;

                            const idItemCarrito = item.idItemCarrito;

                            return (
                                <div
                                    className="carrito-item-fila"
                                    key={`item-${idItemCarrito ?? index}-${index}`}
                                >

                                    <img
                                        src={imagen}
                                        alt={pelicula?.titulo || 'Película'}
                                        className="item-miniatura"
                                    />

                                    <div className="item-info">

                                        <h3>
                                            {pelicula?.titulo || 'Película sin título'}
                                        </h3>

                                        <span className="item-formato">
                                            {pelicula?.formato || 'Edición física'}
                                        </span>

                                        <span className="item-cantidad">
                                            Cantidad: {item.cantidad || 1}
                                        </span>
                                        {descuento && (
                                            <span className="item-descuento-badge">
                                                -{Number(descuento.porcentaje).toLocaleString('es-AR')}% OFF
                                            </span>
                                        )}

                                    </div>

                                    <div className="item-precio">

                                        {precioOriginal !== precioConDescuento && (
                                            <span className="precio-original">
                                                <del>
                                                    ARS {precioOriginal.toLocaleString('es-AR')}
                                                </del>
                                            </span>
                                        )}

                                        <span>
                                            ARS {precioConDescuento.toLocaleString('es-AR')}
                                        </span>

                                    </div>

                                    {tienePermiso('cart-permission-delete') && (
                                        <button
                                        type="button"
                                        className="btn-eliminar-item"
                                        title="Eliminar este ítem del carrito"
                                        disabled={
                                            eliminando === idItemCarrito ||
                                            idItemCarrito == null
                                        }
                                        onClick={() => manejarEliminarItem(idItemCarrito)}
                                    >
                                        {eliminando === idItemCarrito
                                            ? 'Eliminando...'
                                            : '🗑 Eliminar'}
                                        </button>
                                    )}

                                </div>
                            );
                        })}

                        <button
                            className="btn-seguir-explorando"
                            onClick={() => navigate('/')}
                        >
                            &larr; Seguir explorando
                        </button>

                    </div>

                    <aside className="carrito-resumen">

                        <h2>Resumen de compra</h2>

                        <div className="resumen-fila">
                            <span>
                                Subtotal ({cantidadTotal} productos)
                            </span>

                            <span>
                                ARS {total.toLocaleString('es-AR')}
                            </span>
                        </div>

                        {descuentoEstimado > 0 && (
                            <div className="resumen-fila resumen-descuento">
                                <span>Descuentos aplicados</span>
                                <span>− ARS {descuentoEstimado.toLocaleString('es-AR')}</span>
                            </div>
                        )}
                        {descuentoEstimado === 0 && (
                            <div className="resumen-fila resumen-descuento">
                                <span>Descuentos aplicados</span>
                                <span>ARS 0</span>
                            </div>
                        )}

                        <hr />

                        <div className="resumen-total-fila">
                            <strong>Total</strong>

                            <strong className="resumen-total-valor">
                                ARS {Math.max(0, total - descuentoEstimado).toLocaleString('es-AR')}
                            </strong>
                        </div>

                        {tienePermiso('cart-permission-purchase') && (
                            <button
                                className="btn-realizar-compra"
                                onClick={manejarRealizarCompra}
                                disabled={comprando || cantidadTotal === 0}
                            >
                                {comprando
                                    ? 'Procesando compra...'
                                    : 'Realizar compra'}
                            </button>
                        )}

                        <small className="compra-segura">
                            🔒 Compra segura · Precios in ARS
                        </small>

                    </aside>

                </div>
            )}

        </main>
    );
}