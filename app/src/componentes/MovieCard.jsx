import { useNavigate } from 'react-router-dom';
import { calcularPrecioConDescuento } from '../utils/calculosDescuento.js';

function mostrarPrecio(value) {
    return Number(value || 0).toLocaleString('es-AR');
}

export default function MovieCard({ pelicula, descuento }) {
    const navigate = useNavigate();

    // Garantizar obtención del ID si el backend lo envía como 'id' o 'idPelicula'
    const idValido = pelicula.id ?? pelicula.idPelicula;
    const imagenPoster = pelicula.imagenChica || pelicula.imagenGrande;
    const precioOriginal = Number(pelicula.precio || 0);
    const porcentaje = Number(descuento?.porcentaje || 0);
    const precioFinal = descuento
        ? calcularPrecioConDescuento(precioOriginal, porcentaje)
        : precioOriginal;

    const manejarNavegacion = () => {
        if (!idValido) {
            console.error("No se encontró un ID válido para la película:", pelicula);
            return;
        }
        navigate(`/peliculas/${idValido}`);
    };

    return (
        <article className="movie-card">
            <div className="movie-card-img">
                {imagenPoster ? (
                    <img
                        src={imagenPoster}
                        alt={`Póster de ${pelicula.titulo}`}
                    />
                ) : (
                    <div className="imagen-placeholder">
                        <span>Sin Póster</span>
                    </div>
                )}
            </div>

            <div className="movie-card-content">
                <div className="movie-card-main-row">
                    <h2 className="movie-card-title">{pelicula.titulo}</h2>
                    <div className="movie-card-prices">
                        {descuento && (
                            <>
                                <span className="movie-card-discount-badge">
                                    -{mostrarPrecio(porcentaje)}% OFF
                                </span>
                                <del className="movie-card-original-price">
                                    ARS {mostrarPrecio(precioOriginal)}
                                </del>
                            </>
                        )}
                        <span className="movie-card-price">
                            ARS {mostrarPrecio(precioFinal)}
                        </span>
                    </div>
                </div>

                <div className="movie-card-date">
                    Estreno: {pelicula.fechaSalida || 'N/A'}
                </div>

                <div className="movie-card-credits">
                    {pelicula.directores?.length > 0 && (
                        <span className="credit-line">
                            Director: {pelicula.directores.map(d => d.director).join(', ')}
                        </span>
                    )}
                    {pelicula.actores?.length > 0 && (
                        <span className="credit-line">
                            Elenco: {pelicula.actores.map(a => a.actor).join(', ')}
                        </span>
                    )}
                </div>

                <div className="movie-card-action">
                    <button
                        type="button"
                        className="btn-ver-detalle"
                        onClick={manejarNavegacion}
                    >
                        Ver Detalle &gt;
                    </button>
                </div>
            </div>
        </article>
    );
}