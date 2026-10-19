import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { crearPelicula, actualizarPelicula } from '../services/PeliculaServices.js';
import '../styles/AltaDePelicula.css';

export default function MovieForm({
                                      peliculaInicial = null,
                                      textoBoton,
                                      preguntaConfirmacion,
                                      mensajeExito
                                  }) {
    const navigate = useNavigate();
    const [mostrarConfirmacion, setMostrarConfirmacion] = useState(false);

    // Estados básicos
    const [imagenPrincipal, setImagenPrincipal] = useState(peliculaInicial?.imagenGrande || null);
    const [imagenListado, setImagenListado] = useState(peliculaInicial?.imagenChica || null);
    const [condicion, setCondicion] = useState(peliculaInicial?.condicion || '');
    const [formato, setFormato] = useState(peliculaInicial?.formato || '');
    const [genero, setGenero] = useState(peliculaInicial?.genero || '');
    const [stock, setStock] = useState(peliculaInicial?.stock ?? '');
    const [titulo, setTitulo] = useState(peliculaInicial?.titulo || '');
    const [precio, setPrecio] = useState(peliculaInicial?.precio ?? '');
    const [fechaSalida, setFechaSalida] = useState(peliculaInicial?.fechaSalida || '');
    const [sinopsis, setSinopsis] = useState(peliculaInicial?.sinopsis || '');

    // --- LÓGICA PARA DIRECTORES Y ACTORES ---

    // 1. Listas de los que ya están seleccionados en la película
    const [directoresSeleccionados, setDirectoresSeleccionados] = useState(
        peliculaInicial?.directores ? peliculaInicial.directores.map(d => d.director) : []
    );
    const [actoresSeleccionados, setActoresSeleccionados] = useState(
        peliculaInicial?.actores ? peliculaInicial.actores.map(a => a.actor) : []
    );

    // 2. Lo que el usuario está escribiendo en el input
    const [inputDirector, setInputDirector] = useState('');
    const [inputActor, setInputActor] = useState('');

    // 3. Listas disponibles en la base de datos (para sugerir en el desplegable)
    const [directoresDisponibles, setDirectoresDisponibles] = useState([]);
    const [actoresDisponibles, setActoresDisponibles] = useState([]);

    // Cargar listas para autocompletado
    useEffect(() => {
        // TODO: Reemplazar con llamadas reales a tus endpoints de actores y directores si los tenés
        setDirectoresDisponibles([{ director: 'Christopher Nolan' }, { director: 'Quentin Tarantino' }]);
        setActoresDisponibles([{ actor: 'Matthew McConaughey' }, { actor: 'Leonardo DiCaprio' }]);
    }, []);

    // Funciones para agregar a la lista de seleccionados
    const agregarDirector = (e) => {
        e.preventDefault();
        const valor = inputDirector.trim();
        if (valor && !directoresSeleccionados.includes(valor)) {
            setDirectoresSeleccionados([...directoresSeleccionados, valor]);
        }
        setInputDirector('');
    };

    const agregarActor = (e) => {
        e.preventDefault();
        const valor = inputActor.trim();
        if (valor && !actoresSeleccionados.includes(valor)) {
            setActoresSeleccionados([...actoresSeleccionados, valor]);
        }
        setInputActor('');
    };

    // Funciones para quitar de la lista de seleccionados
    const quitarDirector = (nombre) => {
        setDirectoresSeleccionados(directoresSeleccionados.filter(d => d !== nombre));
    };

    const quitarActor = (nombre) => {
        setActoresSeleccionados(actoresSeleccionados.filter(a => a !== nombre));
    };

    // --- ENVÍO DE DATOS ---

    const enviarPelicula = async () => {
        const datosPelicula = {
            titulo,
            precio: parseFloat(precio),
            fechaSalida,
            sinopsis,
            formato,
            genero,
            condicion,
            stock: parseInt(stock),
            directores: directoresSeleccionados.map(d => ({ director: d })),
            actores: actoresSeleccionados.map(a => ({ actor: a }))
        };

        try {
            if (peliculaInicial?.idPelicula) {
                await actualizarPelicula(peliculaInicial.idPelicula, datosPelicula);
            } else {
                await crearPelicula(datosPelicula);
            }

            setMostrarConfirmacion(false);
            alert(mensajeExito);
            navigate('/admin');
        } catch (error) {
            alert("Error al procesar la petición: " + error.message);
            setMostrarConfirmacion(false);
        }
    };

    return (
        <div className="pelicula-form-layout">
            <section className="pelicula-imagenes">
                <label className="imagen-principal">
                    {imagenPrincipal ? (
                        <img src={imagenPrincipal} alt={`Portada de ${titulo}`} />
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
                            if (archivo) setImagenPrincipal(URL.createObjectURL(archivo));
                        }}
                    />
                </label>

                <label className="imagen-listado">
                    {imagenListado ? (
                        <img src={imagenListado} alt={`Listado de ${titulo}`} />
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
                            if (archivo) setImagenListado(URL.createObjectURL(archivo));
                        }}
                    />
                </label>
            </section>

            <section className="pelicula-formulario">
                <div className="pelicula-atributos">
                    <div className="campo-atributo condicion">
                        <label htmlFor="condicion">Condición</label>
                        <select id="condicion" value={condicion} onChange={(e) => setCondicion(e.target.value)}>
                            <option value="" disabled hidden>Seleccionar</option>
                            <option value="NUEVO">Nuevo</option>
                            <option value="USADO">Usado</option>
                        </select>
                    </div>

                    <div className="campo-atributo formato">
                        <label htmlFor="formato">Formato</label>
                        <select id="formato" value={formato} onChange={(e) => setFormato(e.target.value)}>
                            <option value="" disabled hidden>Seleccionar</option>
                            <option value="BLU_RAY">Blu-Ray</option>
                            <option value="DVD">DVD</option>
                            <option value="VHS">VHS</option>
                        </select>
                    </div>

                    <div className="campo-atributo genero">
                        <label htmlFor="genero">Género</label>
                        <select id="genero" value={genero} onChange={(e) => setGenero(e.target.value)}>
                            <option value="" disabled hidden>Seleccionar</option>
                            <option value="ACCION">Acción</option>
                            <option value="CIENCIA_FICCION">Ciencia ficción</option>
                            <option value="COMEDIA">Comedia</option>
                            <option value="DRAMA">Drama</option>
                        </select>
                    </div>

                    <div className="campo-atributo stock">
                        <label htmlFor="stock">Stock</label>
                        <input id="stock" type="number" min="0" placeholder="0" value={stock} onChange={(e) => setStock(e.target.value)} />
                    </div>
                </div>

                <div className="pelicula-cabecera">
                    <input className="campo-titulo" type="text" placeholder="Título de la película" value={titulo} onChange={(e) => setTitulo(e.target.value)} />

                    <div className="campo-precio">
                        <input type="number" min="0" placeholder="0" value={precio} onChange={(e) => setPrecio(e.target.value)} />
                        <span> ARS</span>
                    </div>

                    <div className="pelicula-ficha">
                        {/* SECCIÓN DIRECTORES */}
                        <div className="campo-ficha">
                            <label>Directores</label>

                            <div className="etiquetas-container">
                                {directoresSeleccionados.map((d, index) => (
                                    <span key={index} className="etiqueta-chip">
                                        {d} <button type="button" onClick={() => quitarDirector(d)}>×</button>
                                    </span>
                                ))}
                            </div>

                            <div className="input-agregar-grupo">
                                <input
                                    type="text"
                                    list="lista-directores"
                                    placeholder="Seleccionar o escribir nuevo..."
                                    value={inputDirector}
                                    onChange={(e) => setInputDirector(e.target.value)}
                                    onKeyDown={(e) => e.key === 'Enter' && agregarDirector(e)}
                                />
                                <datalist id="lista-directores">
                                    {directoresDisponibles.map((disp, i) => (
                                        <option key={i} value={disp.director} />
                                    ))}
                                </datalist>
                                <button type="button" className="btn-agregar-chico" onClick={agregarDirector}>+</button>
                            </div>
                        </div>

                        {/* SECCIÓN ELENCO */}
                        <div className="campo-ficha">
                            <label>Elenco</label>

                            <div className="etiquetas-container">
                                {actoresSeleccionados.map((a, index) => (
                                    <span key={index} className="etiqueta-chip">
                                        {a} <button type="button" onClick={() => quitarActor(a)}>×</button>
                                    </span>
                                ))}
                            </div>

                            <div className="input-agregar-grupo">
                                <input
                                    type="text"
                                    list="lista-actores"
                                    placeholder="Seleccionar o escribir nuevo..."
                                    value={inputActor}
                                    onChange={(e) => setInputActor(e.target.value)}
                                    onKeyDown={(e) => e.key === 'Enter' && agregarActor(e)}
                                />
                                <datalist id="lista-actores">
                                    {actoresDisponibles.map((disp, i) => (
                                        <option key={i} value={disp.actor} />
                                    ))}
                                </datalist>
                                <button type="button" className="btn-agregar-chico" onClick={agregarActor}>+</button>
                            </div>
                        </div>

                        {/* SECCIÓN FECHA DE LANZAMIENTO */}
                        <div className="campo-ficha">
                            <label htmlFor="fechaSalida">Lanzamiento</label>
                            <input
                                id="fechaSalida"
                                type="date"
                                min="1895-01-01"
                                max="2030-12-31"
                                value={fechaSalida}
                                onChange={(e) => setFechaSalida(e.target.value)}
                                onClick={(e) => e.target.showPicker?.()}
                            />
                        </div>
                    </div>

                    <div className="pelicula-sinopsis">
                        <h2>Sinopsis de la película</h2>
                        <textarea placeholder="Agregar sinopsis ..." rows="5" value={sinopsis} onChange={(e) => setSinopsis(e.target.value)} />
                    </div>

                    <div className="pelicula-acciones">
                        <button className="boton-agregar" onClick={() => setMostrarConfirmacion(true)}>
                            {textoBoton}
                        </button>
                    </div>
                </div>
            </section>

            {mostrarConfirmacion && (
                <div className="confirmacion-overlay">
                    <div className="confirmacion-card">
                        <h2>¿Estás seguro?</h2>
                        <p>{preguntaConfirmacion}</p>
                        <div className="confirmacion-acciones">
                            <button className="boton-cancelar" onClick={() => setMostrarConfirmacion(false)}>Cancelar</button>
                            <button className="boton-confirmar" onClick={enviarPelicula}>Aceptar</button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}