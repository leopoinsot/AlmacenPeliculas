import { useState, useEffect } from 'react';
import { useParams } from 'react-router-dom';
import { obtenerPeliculaPorId } from '../services/PeliculaServices.js';
import MovieForm from '../componentes/MovieForm.jsx';

export default function ModificarPelicula() {
    const { id } = useParams();

    const [pelicula, setPelicula] = useState(null);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(null);

    useEffect(() => {
        async function cargarPelicula() {
            try {
                const datos = await obtenerPeliculaPorId(id);
                setPelicula(datos);
            } catch (err) {
                setError(err.message);
            } finally {
                setCargando(false);
            }
        }

        cargarPelicula();
    }, [id]);

    if (cargando) {
        return (
            <main className="pelicula-form-page">
                <p>Cargando datos de la película...</p>
            </main>
        );
    }

    if (error) {
        return (
            <main className="pelicula-form-page">
                <p className="error">Error: {error}</p>
            </main>
        );
    }

    if (!pelicula) return null;

    return (
        <main className="pelicula-form-page">
            <MovieForm
                peliculaInicial={pelicula}
                textoBoton="Guardar cambios"
                preguntaConfirmacion="¿Querés guardar los cambios realizados?"
                mensajeExito="Los cambios se realizaron correctamente"
            />
        </main>
    );
}