import { useState, useEffect } from 'react';
import { obtenerPeliculas } from '../services/PeliculaServices.js';
import { obtenerDescuentosPublicados } from '../services/DescuentosServices.js';
import MovieCard from '../componentes/MovieCard.jsx';
import '../styles/CatalogoDePeliculas.css';

export default function CatalogoDePeliculas() {
    const [peliculas, setPeliculas] = useState([]);
    const [descuentos, setDescuentos] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(null);

    useEffect(() => {
        obtenerPeliculas(0)
            .then((datos) => {
                const listaPeliculas = datos.content ? datos.content : datos;
                setPeliculas(listaPeliculas);
                setCargando(false);
            })
            .catch((err) => {
                setError(err.message);
                setCargando(false);
            });
    }, []);

    useEffect(() => {
        let activo = true;
        obtenerDescuentosPublicados()
            .then((datos) => {
                if (activo) setDescuentos(Array.isArray(datos) ? datos : []);
            })
            .catch((err) => {
                console.error('No se pudieron cargar los descuentos publicados:', err);
            });
        return () => {
            activo = false;
        };
    }, []);

    if (cargando) return <main className="catalogo-container"><p>Cargando catálogo...</p></main>;
    if (error) return <main className="catalogo-container"><p className="error">Error: {error}</p></main>;

    return (
        <main className="catalogo-container">
            <header className="catalogo-encabezado">
                <h1>Catálogo de Películas</h1>
                <p>Explorá nuestra colección seleccionada de clásicos del cine y estrenos mundiales.</p>
            </header>

            <section className="catalogo-grilla">
                {peliculas.map((p, index) => {
                    const idUnico = p.id ?? p.idPelicula ?? index;
                    return (
                        <MovieCard
                            key={idUnico}
                            pelicula={p}
                            descuento={descuentos.find(
                                (descuento) => String(descuento.peliculaId) === String(p.id ?? p.idPelicula)
                            )}
                        />
                    );
                })}
            </section>
        </main>
    );
}