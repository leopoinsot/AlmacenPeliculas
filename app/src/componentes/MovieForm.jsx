import { useState } from 'react';
import '../styles/AltaDePelicula.css';

export default function MovieForm({
                                      peliculaInicial = null,
                                      textoBoton,
                                      preguntaConfirmacion,
                                      mensajeExito
                                  }) {
    const [mostrarConfirmacion, setMostrarConfirmacion] = useState(false);

    const [imagenPrincipal, setImagenPrincipal] = useState(
        peliculaInicial?.imagenGrande || null
    );
    const [imagenListado, setImagenListado] = useState(
        peliculaInicial?.imagenChica || null
    );
    const [condicion, setCondicion] = useState(
        peliculaInicial?.condicion || ''
    );
    const [formato, setFormato] = useState(
        peliculaInicial?.formato || ''
    );
    const [genero, setGenero] = useState(
        peliculaInicial?.genero || ''
    );
    const [stock, setStock] = useState(
        peliculaInicial?.stock ?? ''
    );
    const [titulo, setTitulo] = useState(
        peliculaInicial?.titulo || ''
    );
    const [precio, setPrecio] = useState(
        peliculaInicial?.precio ?? ''
    );
    const [director, setDirector] = useState(
        peliculaInicial?.directores ? peliculaInicial.directores.join(', ') : ''
    );
    const [elenco, setElenco] = useState(
        peliculaInicial?.actores ? peliculaInicial.actores.join(', ') : ''
    );
    const [fechaSalida, setFechaSalida] = useState(
        peliculaInicial?.fechaSalida || ''
    );
    const [sinopsis, setSinopsis] = useState(
        peliculaInicial?.sinopsis || ''
    );

    return (
        <div className="pelicula-form-layout">

            {/* IMÁGENES */}
            <section className="pelicula-imagenes">

                <label className="imagen-principal">
                    {imagenPrincipal ? (
                        <img
                            src={imagenPrincipal}
                            alt={`Portada de ${titulo || 'la película'}`}
                        />
                    ) : (
                        <div className="imagen-placeholder">
                            <span>Imagen principal</span>
                            <small>280x420</small>
                        </div>
                    )}

                    <input
                        type="file"
                        accept="image/*"
                        onChange={(e) => {
                            const archivo = e.target.files[0];
                            if (archivo) {
                                setImagenPrincipal(URL.createObjectURL(archivo));
                            }
                        }}
                    />
                </label>

                <label className="imagen-listado">
                    {imagenListado ? (
                        <img
                            src={imagenListado}
                            alt={`Listado de ${titulo || 'la película'}`}
                        />
                    ) : (
                        <div className="imagen-placeholder">
                            <span>Imagen listado</span>
                            <small>150x225</small>
                        </div>
                    )}

                    <input
                        type="file"
                        accept="image/*"
                        onChange={(e) => {
                            const archivo = e.target.files[0];
                            if (archivo) {
                                setImagenListado(URL.createObjectURL(archivo));
                            }
                        }}
                    />
                </label>

            </section>

            {/* FORMULARIO */}
            <section className="pelicula-formulario">

                {/* ATRIBUTOS */}
                <div className="pelicula-atributos">

                    <div className="campo-atributo condicion">
                        <label htmlFor="condicion">Condición</label>
                        <select
                            id="condicion"
                            value={condicion}
                            onChange={(e) => setCondicion(e.target.value)}
                        >
                            <option value="" disabled hidden>Seleccionar</option>
                            <option value="NUEVO">Nuevo</option>
                            <option value="USADO">Usado</option>
                        </select>
                    </div>

                    <div className="campo-atributo formato">
                        <label htmlFor="formato">Formato</label>
                        <select
                            id="formato"
                            value={formato}
                            onChange={(e) => setFormato(e.target.value)}
                        >
                            <option value="" disabled hidden>Seleccionar</option>
                            <option value="DVD">DVD</option>
                            <option value="Blu-Ray">Blu-Ray</option>
                        </select>
                    </div>

                    <div className="campo-atributo genero">
                        <label htmlFor="genero">Género</label>
                        <select
                            id="genero"
                            value={genero}
                            onChange={(e) => setGenero(e.target.value)}
                        >
                            <option value="" disabled hidden>Seleccionar</option>
                            <option value="Acción">Acción</option>
                            <option value="Aventura">Aventura</option>
                            <option value="Comedia">Comedia</option>
                            <option value="Drama">Drama</option>
                            <option value="Terror">Terror</option>
                            <option value="Ciencia Ficción">Ciencia ficción</option>
                        </select>
                    </div>

                    <div className="campo-atributo stock">
                        <label htmlFor="stock">Stock</label>
                        <input
                            id="stock"
                            type="number"
                            min="0"
                            placeholder="0"
                            value={stock}
                            onChange={(e) => setStock(e.target.value)}
                        />
                    </div>

                </div>

                {/* CABECERA Y FICHA */}
                <div className="pelicula-cabecera">

                    <input
                        className="campo-titulo"
                        type="text"
                        placeholder="Título de la película"
                        value={titulo}
                        onChange={(e) => setTitulo(e.target.value)}
                    />

                    <div className="campo-precio">
                        <input
                            type="number"
                            min="0"
                            placeholder="0"
                            value={precio}
                            onChange={(e) => setPrecio(e.target.value)}
                        />
                        <span> ARS</span>
                    </div>

                    <div className="pelicula-ficha">

                        <div className="campo-ficha">
                            <label htmlFor="director">Director</label>
                            <input
                                id="director"
                                type="text"
                                placeholder="Nombre y apellido"
                                value={director}
                                onChange={(e) => setDirector(e.target.value)}
                            />
                        </div>

                        <div className="campo-ficha">
                            <label htmlFor="elenco">Elenco</label>
                            <input
                                id="elenco"
                                type="text"
                                placeholder="nombres...."
                                value={elenco}
                                onChange={(e) => setElenco(e.target.value)}
                            />
                        </div>

                        <div className="campo-ficha">
                            <label htmlFor="fechaSalida">Lanzamiento</label>
                            <input
                                id="fechaSalida"
                                type="date"
                                min="1895-01-01"
                                max="2030-12-31"
                                value={fechaSalida}
                                onChange={(e) => setFechaSalida(e.target.value)}
                                onKeyDown={(e) => e.preventDefault()}
                                onClick={(e) => e.target.showPicker?.()}
                            />
                        </div>

                    </div>

                    {/* SINOPSIS */}
                    <div className="pelicula-sinopsis">
                        <h2>Sinopsis de la película</h2>
                        <textarea
                            placeholder="Agregar sinopsis ..."
                            rows="5"
                            value={sinopsis}
                            onChange={(e) => setSinopsis(e.target.value)}
                        />
                    </div>

                    {/* BOTÓN DE ACCIÓN */}
                    <div className="pelicula-acciones">
                        <button
                            className="boton-agregar"
                            onClick={() => setMostrarConfirmacion(true)}
                        >
                            {textoBoton}
                        </button>
                    </div>

                </div>

            </section>

            {/* MODAL DE CONFIRMACIÓN */}
            {mostrarConfirmacion && (
                <div className="confirmacion-overlay">
                    <div className="confirmacion-card">
                        <h2>¿Estás seguro?</h2>
                        <p>{preguntaConfirmacion}</p>

                        <div className="confirmacion-acciones">
                            <button
                                className="boton-cancelar"
                                onClick={() => setMostrarConfirmacion(false)}
                            >
                                Cancelar
                            </button>

                            <button
                                className="boton-confirmar"
                                onClick={() => {
                                    setMostrarConfirmacion(false);
                                    alert(mensajeExito);
                                }}
                            >
                                Aceptar
                            </button>
                        </div>
                    </div>
                </div>
            )}

        </div>
    );
}