import { useParams, useNavigate } from 'react-router-dom';
import { peliculas } from '../data/PeliculasMock';
import MovieBadge from '../componentes/MovieBadge.jsx';
import '../styles/DetalleDePelicula.css';

export default function DetalleDePelicula() {
    const { id } = useParams();
    const navigate = useNavigate();

    const pelicula = peliculas.find((p) => p.id === Number(id)) || peliculas[0];

    return (
        <main className="detalle-container">
            {/* Estructura principal de 2 columnas */}
            <div className="detalle-grid">
                {/* Columna izquierda: Póster grande vertical con bordes redondeados */}
                <div className="detalle-columna-imagen">
                    <img
                        src={pelicula.imagenGrande}
                        alt={`Póster de ${pelicula.titulo}`}
                    />
                </div>

                {/* Columna derecha: Información detallada */}
                <div className="detalle-columna-info">
                    {/* Etiquetas superiores (Badges) */}
                    <div className="detalle-badges-row">
                        <MovieBadge texto={pelicula.condicion} variante="condicion" />
                        <MovieBadge texto={pelicula.formato} variante="formato" />
                        <MovieBadge texto={pelicula.genero} variante="genero" />
                    </div>

                    {/* Título y Precio */}
                    <h1 className="detalle-titulo">{pelicula.titulo}</h1>

                    <div className="detalle-precio-row">
                        <span className="detalle-precio-valor">
                            ARS {pelicula.precio.toLocaleString('es-AR')}
                        </span>
                        <span className="detalle-precio-etiqueta">ARS</span>
                    </div>

                    {/* Ficha técnica entre líneas divisorias */}
                    <div className="detalle-ficha-tecnica">
                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">Director</span>
                            <span className="ficha-dato">
                                {pelicula.directores.join(', ')}
                            </span>
                        </div>

                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">Elenco</span>
                            <span className="ficha-dato">
                                {pelicula.actores.join(', ')}
                            </span>
                        </div>

                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">Lanzamiento</span>
                            <span className="ficha-dato">
                                {pelicula.fechaSalida}
                            </span>
                        </div>
                    </div>

                    {/* Sinopsis */}
                    <div className="detalle-sinopsis-bloque">
                        <h2>Sinopsis de la Película</h2>
                        <p>{pelicula.sinopsis}</p>
                    </div>
                </div>
            </div>
        </main>
    );
}