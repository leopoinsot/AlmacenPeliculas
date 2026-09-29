import { peliculas } from '../data/PeliculasMock';
import MovieCard from '../componentes/MovieCard.jsx';
import '../styles/CatalogoDePeliculas.css';

export default function CatalogoDePeliculas() {
    // Ordenado desde la más nueva agregada/estrenada a la más vieja
    const peliculasOrdenadas = [...peliculas].sort(
        (a, b) => new Date(b.fechaSalida) - new Date(a.fechaSalida)
    );

    return (
        <main className="catalogo-container">
            <header className="catalogo-encabezado">
                <h1>Catálogo de Películas</h1>
                <p>
                    Explorá nuestra colección seleccionada de clásicos del cine y
                    estrenos mundiales.
                </p>
            </header>

            <section className="catalogo-grilla">
                {peliculasOrdenadas.map((pelicula) => (
                    <MovieCard key={pelicula.id} pelicula={pelicula} />
                ))}
            </section>
        </main>
    );
}