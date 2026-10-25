import { useNavigate } from 'react-router-dom';

export default function MovieCard({ pelicula }) {
    const navigate = useNavigate();

    // Garantizar obtención del ID si el backend lo envía como 'id' o 'idPelicula'
    const idValido = pelicula.id ?? pelicula.idPelicula;
    const imagenPoster = pelicula.imagenChica || pelicula.imagenGrande;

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
                    <span className="movie-card-price">
                        ARS {pelicula.precio?.toLocaleString('es-AR')}
                    </span>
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