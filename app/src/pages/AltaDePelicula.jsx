import MovieForm from '../componentes/MovieForm.jsx';

export default function AltaDePelicula() {
    return (
        <main className="pelicula-form-page">
            <MovieForm
                textoBoton="Agregar película"
                preguntaConfirmacion="¿Querés agregar esta película al catálogo?"
                mensajeExito="La película se agregó correctamente"
            />
        </main>
    );
}