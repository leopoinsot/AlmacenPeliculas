import { useParams } from 'react-router-dom';
import { peliculas } from '../data/PeliculasMock';
import MovieForm from '../componentes/MovieForm.jsx';

export default function ModificarPelicula() {
    const { id } = useParams();

    const pelicula = peliculas.find((p) => p.id === Number(id));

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