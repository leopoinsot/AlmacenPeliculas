import MovieBadge from './MovieBadge.jsx';

export default function MovieTable({ peliculas, onEditar, onEliminar }) {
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
                <div className="pelicula-fila" key={pelicula.id}>

                    {/* TÍTULO */}
                    <div className="pelicula-titulo">
                        <img
                            src={pelicula.imagenChica}
                            alt={`Portada de ${pelicula.titulo}`}
                        />
                        <div>
                            <strong>{pelicula.titulo}</strong>
                            <span>
                                Dir: {pelicula.directores.join(', ')}
                            </span>
                        </div>
                    </div>

                    {/* FORMATO */}
                    <div>
                        <MovieBadge texto={pelicula.formato} clase="formato-badge" />
                    </div>

                    {/* GÉNERO */}
                    <div className="pelicula-genero">
                        {pelicula.genero}
                    </div>

                    {/* PRECIO */}
                    <div className="pelicula-precio">
                        ARS {pelicula.precio.toLocaleString('es-AR')}
                    </div>

                    {/* ACCIONES */}
                    <div className="pelicula-acciones-tabla">
                        <button
                            className="boton-editar"
                            title="Modificar película"
                            onClick={() => onEditar(pelicula.id)}
                        >
                            ✎
                        </button>

                        <button
                            className="boton-eliminar"
                            title="Eliminar película"
                            onClick={() => onEliminar(pelicula.id)}
                        >
                            🗑
                        </button>
                    </div>

                </div>
            ))}

        </section>
    );
}