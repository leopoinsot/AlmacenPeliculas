import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { obtenerPeliculas, eliminarPelicula } from '../services/PeliculaServices.js';
import MovieTable from '../componentes/MovieTable.jsx';
import { useAuth } from '../auth/AuthContext.jsx';
import '../styles/GestionDePeliculas.css';

export default function GestionDePeliculas() {
    const navigate = useNavigate();
    const { tienePermiso } = useAuth();

    const [peliculas, setPeliculas] = useState([]);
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

    const manejarEditar = (id) => {
        navigate(`/admin/editar/${id}`);
    };

    const manejarEliminar = async (id) => {
        if (!window.confirm("¿Estás seguro de que querés eliminar esta película definitivamente?")) {
            return;
        }

        try {
            await eliminarPelicula(id);
            setPeliculas(peliculas.filter(p => (p.idPelicula || p.id) !== id));
        } catch (err) {
            alert("Error al eliminar la película: " + err.message);
        }
    };

    if (cargando) return <main className="gestion-page"><p>Cargando panel...</p></main>;
    if (error) return <main className="gestion-page"><p className="error">Error: {error}</p></main>;

    return (
        <main className="gestion-page">
            <section className="gestion-header">
                <div>
                    <h1>Administración de Películas</h1>
                    <p>Panel de control para la gestión de catálogo de títulos en venta (ABM).</p>
                </div>

                {tienePermiso('movie-permission-create') && (
                    <button
                        className="boton-agregar-pelicula"
                        onClick={() => navigate('/admin/nueva')}
                    >
                        <span>+</span>
                        Agregar Película
                    </button>
                )}
            </section>

            <MovieTable
                peliculas={peliculas}
                onEditar={manejarEditar}
                onEliminar={manejarEliminar}
                puedeEditar={tienePermiso('movie-permission-update')}
                puedeEliminar={tienePermiso('movie-permission-delete')}
            />

            <footer className="gestion-footer">
                <span>Mostrando {peliculas.length} películas en catálogo</span>
                <span>Acciones permitidas bajo rol de Administrador.</span>
            </footer>
        </main>
    );
}