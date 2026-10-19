import { useState, useEffect } from 'react';
import MovieCard from '../componentes/MovieCard.jsx';
import '../styles/CatalogoDePeliculas.css';
import { obtenerPeliculas } from '../services/PeliculaServices.js';


export default function CatalogoDePeliculas() {
    // 1. Patrón de 3 estados
    const [peliculas, setPeliculas] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(null);

    // 2. Efecto para hacer el fetch al montar el componente
    useEffect(() => {
        async function cargarPeliculas() {
            try {
                setCargando(true);
                setError(null);

                const datos = await obtenerPeliculas(0);

                const ordenadas = [...datos].sort(
                    (a, b) =>
                        new Date(b.fechaSalida) - new Date(a.fechaSalida)
                );

                setPeliculas(ordenadas);
            } catch (err) {
                setError(err.message);
            } finally {
                setCargando(false);
            }
        }

        cargarPeliculas();
    }, []);

    // 3. Manejo visual de los estados (Loading y Error)
    if (cargando) return <main className="catalogo-container"><p>Cargando películas desde el servidor...</p></main>;
    if (error) return <main className="catalogo-container"><p className="error">Error al cargar: {error}</p></main>;

    // 4. Renderizado final con los datos reales
    return (
        <main className="catalogo-container">
            <header className="catalogo-encabezado">
                <h1>Catálogo de Películas</h1>
                <p>Explorá nuestra colección seleccionada de clásicos del cine y estrenos mundiales.</p>
            </header>

            <section className="catalogo-grilla">
                {peliculas.map((pelicula) => (
                    <MovieCard key={pelicula.id} pelicula={pelicula} />
                ))}
            </section>
        </main>
    );
}