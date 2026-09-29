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
                {/* Fila principal: Título a la izquierda y Precio en amarillo a la derecha */}
                <div className="movie-card-main-row">
                    <h2 className="movie-card-title">{pelicula.titulo}</h2>
                    <span className="movie-card-price">
                        ARS {pelicula.precio.toLocaleString('es-AR')}
                    </span>
                </div>

                {/* Fecha debajo del título en gris oscuro */}
                <p className="movie-card-date">
                    Estreno: {pelicula.fechaSalida}
                </p>

                {/* Créditos: dos líneas en gris claro (Elenco truncado con ...) */}
                <div className="movie-card-credits">
                    <p className="credit-line">
                        Director: {pelicula.directores.join(', ')}
                    </p>
                    <p className="credit-line">
                        Elenco: {pelicula.actores.join(', ')}
                    </p>
                </div>

                {/* Acción: Línea divisoria sutil y botón centrado */}
                <div className="movie-card-action">
                    <button
                        className="btn-ver-detalle"
                        onClick={() => navigate(`/pelicula/${pelicula.id}`)}
                    >
                        Ver Detalle &gt;
                    </button>
                </div>
            </div>
        </article>
    );
}