import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import MovieBadge from '../componentes/MovieBadge.jsx';
import '../styles/DetalleDePelicula.css';

export default function DetalleDePelicula() {
    const { id } = useParams();
    const navigate = useNavigate();

    const [pelicula, setPelicula] = useState(null);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(null);

    useEffect(() => {
        fetch(`http://localhost:8080/peliculas/${id}`)
            .then((respuesta) => {
                if (!respuesta.ok) throw new Error("Película no encontrada");
                return respuesta.json();
            })
            .then((datos) => {
                setPelicula(datos);
                setCargando(false);
            })
            .catch((err) => {
                setError(err.message);
                setCargando(false);
            });
    }, [id]); // Dependencia del ID por si cambia en la URL

    if (cargando) return <main className="detalle-container"><p>Cargando detalle...</p></main>;
    if (error) return <main className="detalle-container"><p>Error: {error}</p></main>;
    if (!pelicula) return null;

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
                            ARS {pelicula.precio?.toLocaleString('es-AR')}
                        </span>
                        <span className="detalle-precio-etiqueta">ARS</span>
                    </div>

                    {/* Ficha técnica entre líneas divisorias */}
                    <div className="detalle-ficha-tecnica">
                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">Director</span>
                            <span className="ficha-dato">
                                {/* Extraemos el nombre de cada DirectorDTO */}
                                {pelicula.directores?.map(d => d.nombre).join(', ')}
                            </span>
                        </div>

                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">Elenco</span>
                            <span className="ficha-dato">
                                {/* Extraemos el nombre de cada ActorDTO */}
                                {pelicula.actores?.map(a => a.nombre).join(', ')}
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