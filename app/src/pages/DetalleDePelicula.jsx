import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';

import { obtenerPeliculaPorId } from '../services/PeliculaServices.js';
import { agregarAlCarrito } from '../services/CarritoServices.js';
import { crearRating, obtenerRatingsDePelicula } from '../services/RatingsServices.js';
import { obtenerDescuentosPublicados } from '../services/DescuentosServices.js';
import { calcularPrecioConDescuento } from '../utils/calculosDescuento.js';

import { useCarrito } from '../componentes/CarritoContext.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

import MovieBadge from '../componentes/MovieBadge.jsx';

import '../styles/DetalleDePelicula.css';

export default function DetalleDePelicula() {
    const { id } = useParams();
    const navigate = useNavigate();

    const [pelicula, setPelicula] = useState(null);
    const [descuento, setDescuento] = useState(null);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(null);
    const [agregando, setAgregando] = useState(false);
    const [ratings, setRatings] = useState([]);
    const [cargandoRatings, setCargandoRatings] = useState(true);
    const [errorRatings, setErrorRatings] = useState(null);
    const [estrellas, setEstrellas] = useState('5');
    const [comentario, setComentario] = useState('');
    const [enviandoRating, setEnviandoRating] = useState(false);
    const [mensajeRating, setMensajeRating] = useState(null);
    const [errorEnvioRating, setErrorEnvioRating] = useState(null);

    const {
        actualizarCantidadCarrito
    } = useCarrito();
    const { autenticado, tieneRol, tienePermiso, iniciarSesion } = useAuth();
    const puedeComprar = autenticado && tienePermiso('cart-permission-add');
    const puedeCalificar = autenticado && tieneRol('carrito:cliente');

    useEffect(() => {
        let activo = true;

        Promise.resolve()
            .then(() => {
                if (!activo) return null;
                setCargando(true);
                setError(null);
                return obtenerPeliculaPorId(id);
            })
            .then((datos) => {
                if (activo && datos) {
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

    useEffect(() => {
        let activo = true;
        obtenerDescuentosPublicados()
            .then((descuentos) => {
                if (!activo) return;
                const vigente = Array.isArray(descuentos)
                    ? descuentos.find((item) => String(item.peliculaId) === String(id))
                    : null;
                setDescuento(vigente || null);
            })
            .catch((err) => {
                console.error('No se pudo cargar el descuento publicado de la película:', err);
            });
        return () => {
            activo = false;
        };
    }, [id]);

    useEffect(() => {
        let activo = true;
        if (!autenticado) {
            Promise.resolve().then(() => {
                if (activo) {
                    setRatings([]);
                    setErrorRatings('Iniciá sesión para consultar las calificaciones de esta película.');
                    setCargandoRatings(false);
                }
            });
            return () => {
                activo = false;
            };
        }

        Promise.resolve()
            .then(() => {
                if (!activo) return [];
                setCargandoRatings(true);
                setErrorRatings(null);
                return obtenerRatingsDePelicula(id);
            })
            .then((datos) => {
                if (activo) setRatings(Array.isArray(datos) ? datos : []);
            })
            .catch((err) => {
                if (activo) setErrorRatings(err.message || 'No se pudieron cargar las calificaciones.');
            })
            .finally(() => {
                if (activo) setCargandoRatings(false);
            });
        return () => {
            activo = false;
        };
    }, [id, autenticado]);

    const recargarRatings = async () => {
        const datos = await obtenerRatingsDePelicula(id);
        setRatings(Array.isArray(datos) ? datos : []);
        setErrorRatings(null);
    };

    const manejarEnvioRating = async (event) => {
        event.preventDefault();
        setMensajeRating(null);
        setErrorEnvioRating(null);
        try {
            setEnviandoRating(true);
            await crearRating(id, {
                estrellas: Number(estrellas),
                comentario: comentario.trim()
            });
            setComentario('');
            setMensajeRating('Tu calificación se envió correctamente.');
            await recargarRatings();
        } catch (err) {
            if (err.status === 409) {
                setErrorEnvioRating('Ya calificaste esta película. Cada cliente puede enviar una sola calificación.');
            } else {
                setErrorEnvioRating(err.message || 'No se pudo enviar tu calificación.');
            }
        } finally {
            setEnviandoRating(false);
        }
    };

    const stockDisponible = Number(pelicula?.stock ?? 0);
    const hayStock = stockDisponible > 0;
    const precioOriginal = Number(pelicula?.precio || 0);
    const precioFinal = descuento
        ? calcularPrecioConDescuento(precioOriginal, descuento.porcentaje)
        : precioOriginal;
    const promedioEstrellas = ratings.length
        ? ratings.reduce((total, rating) => total + Number(rating.estrellas || 0), 0) / ratings.length
        : 0;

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
                        {descuento && (
                            <>
                                <span className="detalle-descuento-badge">
                                    -{Number(descuento.porcentaje).toLocaleString('es-AR')}% OFF
                                </span>
                                <del className="detalle-precio-original">
                                    ARS {precioOriginal.toLocaleString('es-AR')}
                                </del>
                            </>
                        )}
                        <span className="detalle-precio-valor">
                            ARS {precioFinal.toLocaleString('es-AR')}
                        </span>
                        <span className="detalle-precio-etiqueta">
                            {descuento ? 'Precio final con descuento' : 'Precio final'}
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

                    <section className="detalle-ratings" aria-labelledby="ratings-titulo">
                        <div className="ratings-encabezado">
                            <div>
                                <h2 id="ratings-titulo">Calificaciones y comentarios</h2>
                                {!cargandoRatings && !errorRatings && (
                                    <p>
                                        {ratings.length
                                            ? `Promedio ${promedioEstrellas.toFixed(1)} de 5 · ${ratings.length} ${
                                                ratings.length === 1 ? 'voto' : 'votos'
                                            }`
                                            : 'Esta película todavía no tiene calificaciones.'}
                                    </p>
                                )}
                            </div>
                            {ratings.length > 0 && (
                                <strong aria-label={`Promedio de ${promedioEstrellas.toFixed(1)} sobre 5`}>
                                    ★ {promedioEstrellas.toFixed(1)}/5
                                </strong>
                            )}
                        </div>

                        {cargandoRatings && <p className="ratings-estado">Cargando calificaciones...</p>}
                        {errorRatings && <p className="ratings-error" role="alert">{errorRatings}</p>}
                        {!cargandoRatings && !errorRatings && ratings.length > 0 && (
                            <div className="ratings-lista">
                                {ratings.map((rating) => (
                                    <article className="rating-item" key={rating.ratingId}>
                                        <div className="rating-item-cabecera">
                                            <strong>Cliente</strong>
                                            <span>{'★'.repeat(Number(rating.estrellas || 0))}</span>
                                            <time dateTime={rating.createdAt}>
                                                {rating.createdAt
                                                    ? new Date(rating.createdAt).toLocaleDateString('es-AR')
                                                    : ''}
                                            </time>
                                        </div>
                                        <p>{rating.comentario}</p>
                                    </article>
                                ))}
                            </div>
                        )}

                        {puedeCalificar && (
                            <form className="rating-form" onSubmit={manejarEnvioRating}>
                                <h3>Dejá tu calificación</h3>
                                <label>
                                    Estrellas
                                    <select
                                        value={estrellas}
                                        onChange={(event) => setEstrellas(event.target.value)}
                                        required
                                    >
                                        {[5, 4, 3, 2, 1].map((valor) => (
                                            <option key={valor} value={valor}>{valor} de 5</option>
                                        ))}
                                    </select>
                                </label>
                                <label>
                                    Comentario
                                    <textarea
                                        value={comentario}
                                        onChange={(event) => setComentario(event.target.value)}
                                        required
                                        minLength="1"
                                        maxLength="2000"
                                        rows="4"
                                        placeholder="Contanos qué te pareció esta película"
                                    />
                                </label>
                                {mensajeRating && <p className="ratings-exito" role="status">{mensajeRating}</p>}
                                {errorEnvioRating && <p className="ratings-error" role="alert">{errorEnvioRating}</p>}
                                <button type="submit" disabled={enviandoRating || !comentario.trim()}>
                                    {enviandoRating ? 'Enviando...' : 'Enviar calificación'}
                                </button>
                            </form>
                        )}
                    </section>

                </div>

            </div>

        </main>
    );
}