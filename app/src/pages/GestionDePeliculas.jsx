import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import MovieTable from '../componentes/MovieTable.jsx';
import '../styles/GestionDePeliculas.css';

export default function GestionDePeliculas() {
    const navigate = useNavigate();

    // 1. Patrón de 3 estados
    const [peliculas, setPeliculas] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(null);

    // 2. Traer los datos reales al entrar a la pantalla
    useEffect(() => {
        fetch('http://localhost:8080/peliculas?page=0')
            .then((respuesta) => {
                if (!respuesta.ok) throw new Error("Error al cargar el inventario");
                return respuesta.json();
            })
            .then((datos) => {
                setPeliculas(datos);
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

    // 3. Lógica real para eliminar la película
    const manejarEliminar = async (id) => {
        // Confirmación nativa para evitar clicks por accidente
        if (!window.confirm("¿Estás seguro de que querés eliminar esta película definitivamente?")) {
            return;
        }

        try {
            // Ejecutamos la petición DELETE
            const response = await fetch(`http://localhost:8080/peliculas/${id}`, {
                method: 'DELETE'
            });

            if (response.ok) {
                // Si el backend borró con éxito (código 204), actualizamos el estado de React.
                // Filtramos la tabla para sacar la película eliminada sin tener que recargar la página web.
                setPeliculas(peliculas.filter(p => p.idPelicula !== id));
            } else {
                alert("Hubo un problema al eliminar la película.");
            }
        } catch (err) {
            alert("Error de conexión: " + err.message);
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

                <button
                    className="boton-agregar-pelicula"
                    onClick={() => navigate('/admin/nueva')}
                >
                    <span>+</span>
                    Agregar Película
                </button>
            </section>

            {/* Pasamos el array de estado en lugar del mock */}
            <MovieTable
                peliculas={peliculas}
                onEditar={manejarEditar}
                onEliminar={manejarEliminar}
            />

            <footer className="gestion-footer">
                <span>Mostrando {peliculas.length} películas en catálogo</span>
                <span>Acciones permitidas bajo rol de Administrador.</span>
            </footer>
        </main>
    );
}