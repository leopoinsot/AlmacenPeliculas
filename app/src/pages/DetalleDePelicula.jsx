import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { obtenerPeliculaPorId } from '../services/PeliculaServices.js';
import MovieBadge from '../componentes/MovieBadge.jsx';
import '../styles/DetalleDePelicula.css';

export default function DetalleDePelicula() {
    const { id } = useParams();
    const navigate = useNavigate();

    const [pelicula, setPelicula] = useState(null);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(null);

    useEffect(() => {
        obtenerPeliculaPorId(id)
            .then((datos) => {
                setPelicula(datos);
                setCargando(false);
            })
            .catch((err) => {
                setError(err.message);
                setCargando(false);
            });
    }, [id]);

    if (cargando) return <main className="detalle-container"><p>Cargando detalle...</p></main>;
    if (error) return <main className="detalle-container"><p>Error: {error}</p></main>;
    if (!pelicula) return null;

    return (
        <main className="detalle-container">
            {/* Botón para volver */}
            <button
                className="btn-volver-catalogo"
                onClick={() => navigate(-1)}
            >
                &lt; Volver
            </button>

            {/* Estructura principal de 2 columnas */}
            <div className="detalle-grid">
                <div className="detalle-columna-imagen">
                    <img
                        src={pelicula.imagenGrande}
                        alt={`Póster de ${pelicula.titulo}`}
                    />
                </div>

                {/* Columna derecha: Información detallada */}
                <div className="detalle-columna-info">
                    {/* Etiquetas superiores (Solo se muestran si tienen valor) */}
                    <div className="detalle-badges-row">
                        {pelicula.condicion && <MovieBadge texto={pelicula.condicion} variante="condicion" />}
                        {pelicula.formato && <MovieBadge texto={pelicula.formato} variante="formato" />}
                        {pelicula.genero && <MovieBadge texto={pelicula.genero} variante="genero" />}
                    </div>

                    {/* Título y Precio */}
                    <h1 className="detalle-titulo">{pelicula.titulo}</h1>

                    <div className="detalle-precio-row">
                        <span className="detalle-precio-valor">
                            ARS {pelicula.precio?.toLocaleString('es-AR')}
                        </span>
                        <span className="detalle-precio-etiqueta">ARS</span>
                    </div>

                    {/* Ficha técnica completa */}
                    <div className="detalle-ficha-tecnica">
                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">Director</span>
                            <span className="ficha-dato">
                                {pelicula.directores?.map(d => d.director || d.nombre).join(', ')}
                            </span>
                        </div>

                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">Elenco</span>
                            <span className="ficha-dato">
                                {pelicula.actores?.map(a => a.actor || a.nombre).join(', ')}
                            </span>
                        </div>

                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">Lanzamiento</span>
                            <span className="ficha-dato">
                                {pelicula.fechaSalida}
                            </span>
                        </div>

                        <div className="ficha-fila">
                            <span className="ficha-etiqueta">Stock</span>
                            <span className="ficha-dato">
                                {pelicula.stock} unidades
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