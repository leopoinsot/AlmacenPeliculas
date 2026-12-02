import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';

import { obtenerPeliculaPorId } from '../services/PeliculaServices.js';
import { agregarAlCarrito } from '../services/CarritoServices.js';

import { useCarrito } from '../componentes/CarritoContext.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

import MovieBadge from '../componentes/MovieBadge.jsx';

import '../styles/DetalleDePelicula.css';

export default function DetalleDePelicula() {
    const { id } = useParams();
    const navigate = useNavigate();

    const [pelicula, setPelicula] = useState(null);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(null);
    const [agregando, setAgregando] = useState(false);

    const {
        actualizarCantidadCarrito
    } = useCarrito();
    const { autenticado, tienePermiso, iniciarSesion } = useAuth();
    const puedeComprar = autenticado && tienePermiso('cart-permission-add');

    useEffect(() => {
        let activo = true;

        setCargando(true);
        setError(null);

        obtenerPeliculaPorId(id)
            .then((datos) => {
                if (activo) {
                    setPelicula(datos);
                }
            })
            .catch((err) => {
                if (activo) {
                    setError(err.message);
                }
            })
            .finally(() => {
                if (activo) {
                    setCargando(false);
                }
            });

        return () => {
            activo = false;
        };
    }, [id]);

    const stockDisponible = Number(pelicula?.stock ?? 0);
    const hayStock = stockDisponible > 0;

    const manejarAgregarAlCarrito = async () => {
        if (!pelicula || !hayStock || agregando || !puedeComprar) return;

        try {
            setAgregando(true);

            await agregarAlCarrito(pelicula.idPelicula || pelicula.id);

            await actualizarCantidadCarrito();

            alert('¡Película agregada al carrito con éxito!');

        } catch (err) {
            alert('No se pudo agregar al carrito: ' + err.message);

        } finally {
            setAgregando(false);
        }
    };

    if (cargando) {
        return (
            <main className="detalle-container">
                <p className="detalle-mensaje">
                    Cargando detalle...
                </p>
            </main>
        );
    }

    if (error) {
        return (
            <main className="detalle-container">
                <p className="detalle-mensaje">
                    Error: {error}
                </p>

                <button
                    className="btn-volver-catalogo"
                    onClick={() => navigate(-1)}
                >
                    ← Volver
                </button>
            </main>
        );
    }

    if (!pelicula) return null;

    return (
        <main className="detalle-container">

            <button
                className="btn-volver-catalogo"
                onClick={() => navigate(-1)}
            >
                ← Volver al catálogo
            </button>

            <div className="detalle-grid">

                <div className="detalle-columna-imagen">
                    <img
                        src={pelicula.imagenGrande || pelicula.imagenChica}
                        alt={`Póster de ${pelicula.titulo}`}
                    />
                </div>

                <div className="detalle-columna-info">

                    <div className="detalle-badges-row">

                        {pelicula.condicion && (
                            <MovieBadge
                                texto={pelicula.condicion}
                                variante="condicion"
                            />
                        )}

                        {pelicula.formato && (
                            <MovieBadge
                                texto={pelicula.formato}
                                variante="formato"
                            />
                        )}

                        {pelicula.genero && (
                            <MovieBadge
                                texto={pelicula.genero}
                                variante="genero"
                            />
                        )}

                    </div>

                    <h1 className="detalle-titulo">
                        {pelicula.titulo}
                    </h1>

                    <div className="detalle-precio-row">

                        <span className="detalle-precio-valor">
                            ARS{' '}
                            {pelicula.precio?.toLocaleString('es-AR') ?? '0'}
                        </span>

                        <span className="detalle-precio-etiqueta">
                            Precio final
                        </span>

                    </div>

                    <div
                        className={`detalle-stock ${
                            hayStock
                                ? 'detalle-stock-disponible'
                                : 'detalle-stock-agotado'
                        }`}
                    >

                        <span className="detalle-stock-icono">
                            {hayStock ? '✓' : '!'}
                        </span>

                        <div className="detalle-stock-texto">

                            <span className="detalle-stock-titulo">
                                {hayStock
                                    ? 'Disponible'
                                    : 'Producto agotado'}
                            </span>

                            <span className="detalle-stock-cantidad">
                                {hayStock
                                    ? `${stockDisponible} ${
                                        stockDisponible === 1
                                            ? 'unidad'
                                            : 'unidades'
                                    }`
                                    : 'No hay unidades disponibles actualmente'}
                            </span>

                        </div>

                    </div>

                    <div className="detalle-ficha-tecnica">

                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">
                                Director
                            </span>

                            <span className="ficha-dato">
                                {pelicula.directores
                                    ?.map((d) => d.director || d.nombre)
                                    .join(', ') || 'No especificado'}
                            </span>
                        </div>

                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">
                                Elenco
                            </span>

                            <span className="ficha-dato">
                                {pelicula.actores
                                    ?.map((a) => a.actor || a.nombre)
                                    .join(', ') || 'No especificado'}
                            </span>
                        </div>

                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">
                                Lanzamiento
                            </span>

                            <span className="ficha-dato">
                                {pelicula.fechaSalida || 'No especificado'}
                            </span>
                        </div>

                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">
                                Stock
                            </span>

                            <span className="ficha-dato">
                                {stockDisponible} unidades
                            </span>
                        </div>

                    </div>

                    <div className="detalle-sinopsis-bloque">

                        <h2>Sinopsis de la película</h2>

                        <p>
                            {pelicula.sinopsis || 'Sinopsis no disponible.'}
                        </p>

                    </div>

                    <div className="detalle-acciones">

                        {puedeComprar && (
                            <button
                                className={`btn-agregar-carrito-principal ${
                                    !hayStock ? 'btn-carrito-agotado' : ''
                                }`}
                                onClick={manejarAgregarAlCarrito}
                                disabled={!hayStock || agregando}
                            >

                                <svg
                                    className="icono-carrito"
                                    viewBox="0 0 24 24"
                                    fill="none"
                                    stroke="currentColor"
                                    strokeWidth="1.8"
                                    strokeLinecap="round"
                                    strokeLinejoin="round"
                                    aria-hidden="true"
                                >
                                    <circle cx="9" cy="21" r="1" />
                                    <circle cx="20" cy="21" r="1" />

                                    <path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6" />
                                </svg>

                                <span>
                                    {!hayStock
                                        ? 'Sin stock disponible'
                                        : agregando
                                            ? 'Agregando...'
                                            : 'Agregar al carrito'}
                                </span>

                                {hayStock && !agregando && (
                                    <span className="carrito-flecha">
                                        →
                                    </span>
                                )}

                            </button>
                        )}

                        {!autenticado && (
                            <button
                                type="button"
                                className="btn-agregar-carrito-principal"
                                onClick={iniciarSesion}
                            >
                                Iniciar sesión para comprar
                            </button>
                        )}

                        <p className="detalle-compra-nota">
                            <span>✓</span> Unidades sujetas a disponibilidad
                        </p>

                    </div>

                </div>

            </div>

        </main>
    );
}