import { useNavigate } from 'react-router-dom';

export default function MovieCard({ pelicula }) {
    const navigate = useNavigate();

    return (
        <article className="movie-card">
            {/* Imagen: Póster vertical ocupando todo el ancho superior */}
            <div className="movie-card-img">
                <img
                    src={pelicula.imagenChica}
                    alt={`Póster de ${pelicula.titulo}`}
                />
            </div>

            <div className="movie-card-content">
                {/* Título y precio */}
                <div className="movie-card-main-row">
                    <h2 className="movie-card-title">
                        {pelicula.titulo}
                    </h2>

                    <span className="movie-card-price">
                        ARS {pelicula.precio?.toLocaleString('es-AR')}
                    </span>
                </div>

                {/* Fecha de estreno */}
                <p className="movie-card-date">
                    Estreno: {pelicula.fechaSalida}
                </p>

                {/* Directores y elenco */}
                <div className="movie-card-credits">
                    <p className="credit-line">
                        Director: {pelicula.directores
                        ?.map((director) => director.director)
                        .join(', ')}
                    </p>

                    <p className="credit-line">
                        Elenco: {pelicula.actores
                        ?.map((actor) => actor.actor)
                        .join(', ')}
                    </p>
                </div>

                {/* Botón para ver el detalle */}
                <div className="movie-card-action">
                    <button
                        className="btn-ver-detalle"
                        onClick={() => navigate(`/pelicula/${pelicula.idPelicula}`)}
                    >
                        Ver Detalle &gt;
                    </button>
                </div>
            </div>
        </article>
    );
}