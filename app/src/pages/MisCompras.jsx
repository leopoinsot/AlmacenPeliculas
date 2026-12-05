import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { obtenerHistorialDeCompras } from '../services/ComprasServices.js';
import '../styles/MisCompras.css';

function dinero(value, currency = 'ARS') {
    return Number(value || 0).toLocaleString('es-AR', {
        style: 'currency',
        currency: currency || 'ARS'
    });
}

function fecha(value) {
    if (!value) return 'Fecha no disponible';
    return new Date(value).toLocaleString('es-AR', {
        dateStyle: 'medium',
        timeStyle: 'short'
    });
}

function totalFinal(compra) {
    if (Number.isFinite(compra.totalFinalMinor)) return compra.totalFinalMinor / 100;
    return Number(compra.total || 0);
}

function descuentoAplicado(compra) {
    if (Number.isFinite(compra.descuentoAplicadoMinor)) {
        return compra.descuentoAplicadoMinor / 100;
    }
    return Number(compra.descuentoAplicado || 0);
}

export default function MisCompras() {
    const [compras, setCompras] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(null);

    const cargarCompras = useCallback(async () => {
        setCargando(true);
        setError(null);
        try {
            const datos = await obtenerHistorialDeCompras();
            setCompras(Array.isArray(datos) ? datos : []);
        } catch (err) {
            setError(err.message || 'No se pudo cargar tu historial de compras.');
        } finally {
            setCargando(false);
        }
    }, []);

    useEffect(() => {
        let activo = true;
        obtenerHistorialDeCompras()
            .then((datos) => {
                if (activo) setCompras(Array.isArray(datos) ? datos : []);
            })
            .catch((err) => {
                if (activo) setError(err.message || 'No se pudo cargar tu historial de compras.');
            })
            .finally(() => {
                if (activo) setCargando(false);
            });
        return () => {
            activo = false;
        };
    }, []);

    if (cargando) {
        return <main className="mis-compras-page"><p>Cargando tus compras...</p></main>;
    }

    if (error) {
        return (
            <main className="mis-compras-page">
                <p className="mis-compras-error" role="alert">{error}</p>
                <button type="button" onClick={cargarCompras}>Reintentar</button>
            </main>
        );
    }

    return (
        <main className="mis-compras-page">
            <header className="mis-compras-header">
                <div>
                    <h1>Mis compras</h1>
                    <p>Consultá el estado y el detalle de tus compras confirmadas.</p>
                </div>
            </header>
            {compras.length === 0 ? (
                <section className="mis-compras-vacio">
                    <h2>Todavía no tenés compras registradas</h2>
                    <p>Cuando completes una compra, vas a encontrarla acá.</p>
                    <Link to="/">Explorar catálogo</Link>
                </section>
            ) : (
                <div className="mis-compras-lista">
                    {compras.map((compra) => {
                        const currency = compra.moneda || 'ARS';
                        return (
                            <article className="compra-card" key={compra.idCompra}>
                                <header className="compra-card-header">
                                    <div>
                                        <h2>Compra #{compra.idCompra}</h2>
                                        <p>{fecha(compra.fecha)}</p>
                                    </div>
                                    <span className="compra-estado">{compra.estado || 'CONFIRMED'}</span>
                                </header>
                                <div className="compra-detalles">
                                    {(compra.detalles || []).map((detalle, index) => (
                                        <div
                                            className="compra-detalle-fila"
                                            key={detalle.idDetalleCompra || `${compra.idCompra}-${index}`}
                                        >
                                            <div>
                                                <strong>{detalle.pelicula?.titulo || 'Película'}</strong>
                                                <span>Cantidad: {detalle.cantidad}</span>
                                            </div>
                                            <span>
                                                Unitario: {dinero(detalle.precioUnitario, currency)}
                                            </span>
                                        </div>
                                    ))}
                                </div>
                                <footer className="compra-totales">
                                    <div>
                                        <span>Descuento aplicado</span>
                                        <strong>− {dinero(descuentoAplicado(compra), currency)}</strong>
                                    </div>
                                    <div className="compra-total-final">
                                        <span>Total final</span>
                                        <strong>{dinero(totalFinal(compra), currency)}</strong>
                                    </div>
                                </footer>
                            </article>
                        );
                    })}
                </div>
            )}
        </main>
    );
}
