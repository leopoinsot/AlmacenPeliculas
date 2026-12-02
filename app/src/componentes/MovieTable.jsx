import MovieBadge from './MovieBadge.jsx';

export default function MovieTable({ peliculas, onEditar, onEliminar, puedeEditar, puedeEliminar }) {
    return (
        <section className="peliculas-tabla">
            <div className="tabla-header">
                <span>Título</span>
                <span>Formato</span>
                <span>Género</span>
                <span>Precio</span>
                <span>Acciones</span>
            </div>

            {peliculas.map((pelicula) => (
                <div
                    className="pelicula-fila"
                    key={pelicula.idPelicula}
                >
                    {/* Título y director */}
                    <div className="pelicula-titulo">
                        <img
                            src={pelicula.imagenChica}
                            alt={`Portada de ${pelicula.titulo}`}
                        />

                        <div>
                            <strong>{pelicula.titulo}</strong>

                            <span>
                                Dir: {pelicula.directores
                                ?.map((director) => director.director)
                                .join(', ')}
                            </span>
                        </div>
                    </div>

                    {/* Formato */}
                    <div>
                        <MovieBadge
                            texto={pelicula.formato}
                            clase="formato-badge"
                        />
                    </div>

                    {/* Género */}
                    <div className="pelicula-genero">
                        {pelicula.genero}
                    </div>

                    {/* Precio */}
                    <div className="pelicula-precio">
                        ARS {pelicula.precio?.toLocaleString('es-AR')}
                    </div>

                    {/* Acciones */}
                    <div className="pelicula-acciones-tabla">
                        {puedeEditar && (
                            <button
                                className="boton-editar"
                                title="Modificar película"
                                onClick={() => onEditar(pelicula.idPelicula)}
                            >
                                ✎
                            </button>
                        )}

                        {puedeEliminar && (
                            <button
                                className="boton-eliminar"
                                title="Eliminar película"
                                onClick={() => onEliminar(pelicula.idPelicula)}
                            >
                                🗑
                            </button>
                        )}
                    </div>
                </div>
            ))}
        </section>
    );
}