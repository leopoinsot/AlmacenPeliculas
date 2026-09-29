import { useNavigate } from 'react-router-dom';
import { peliculas } from '../data/PeliculasMock';
import MovieTable from '../componentes/MovieTable.jsx';
import '../styles/GestionDePeliculas.css';

export default function GestionDePeliculas() {
    const navigate = useNavigate();

    const manejarEditar = (id) => {
        navigate(`/admin/editar/${id}`);
    };

    const manejarEliminar = (id) => {
        console.log('Eliminar película con ID:', id);
    };

    return (
        <main className="gestion-page">

            {/* ENCABEZADO */}
            <section className="gestion-header">
                <div>
                    <h1>Administración de Películas</h1>
                    <p>
                        Panel de control para la gestión de catálogo de títulos en venta (ABM).
                    </p>
                </div>

                <button
                    className="boton-agregar-pelicula"
                    onClick={() => navigate('/admin/nueva')}
                >
                    <span>+</span>
                    Agregar Película
                </button>
            </section>

            {/* COMPONENTE TABLA */}
            <MovieTable
                peliculas={peliculas}
                onEditar={manejarEditar}
                onEliminar={manejarEliminar}
            />

            {/* PIE */}
            <footer className="gestion-footer">
                <span>
                    Mostrando {peliculas.length} películas en catálogo
                </span>
                <span>
                    Acciones permitidas bajo rol de Administrador.
                </span>
            </footer>

        </main>
    );
}