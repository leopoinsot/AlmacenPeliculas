import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';
import {
    crearPelicula,
    actualizarPelicula,
    obtenerActores,
    obtenerDirectores,
    crearActor,
    crearDirector,
    eliminarActor,
    eliminarDirector
} from '../services/PeliculaServices.js';
import '../styles/AltaDePelicula.css';

export default function MovieForm({
                                      peliculaInicial = null,
                                      textoBoton,
                                      preguntaConfirmacion,
                                      mensajeExito
                                  }) {
    const navigate = useNavigate();
    const { tienePermiso } = useAuth();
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

    // --- LÓGICA DIRECTORES Y ACTORES ---
    const [directoresSeleccionados, setDirectoresSeleccionados] = useState(
        peliculaInicial?.directores ? peliculaInicial.directores.map(d => d.director) : []
    );
    const [actoresSeleccionados, setActoresSeleccionados] = useState(
        peliculaInicial?.actores ? peliculaInicial.actores.map(a => a.actor) : []
    );

    const [inputDirector, setInputDirector] = useState('');
    const [inputActor, setInputActor] = useState('');

    const [directoresDisponibles, setDirectoresDisponibles] = useState([]);
    const [actoresDisponibles, setActoresDisponibles] = useState([]);

    useEffect(() => {
        cargarSugerencias();
    }, []);

    const cargarSugerencias = async () => {
        try {
            const [directores, actores] = await Promise.all([
                obtenerDirectores(),
                obtenerActores()
            ]);
            setDirectoresDisponibles(directores || []);
            setActoresDisponibles(actores || []);
        } catch (error) {
            console.error("Error al cargar actores o directores:", error);
        }
    };

    // Función auxiliar para convertir archivos de imagen a Base64 persistentemente
    const convertirABase64 = (archivo) => {
        return new Promise((resolve, reject) => {
            const lector = new FileReader();
            lector.readAsDataURL(archivo);
            lector.onload = () => resolve(lector.result);
            lector.onerror = (error) => reject(error);
        });
    };

    const agregarDirector = async (e) => {
        e?.preventDefault();
        const valor = inputDirector.trim();
        if (!valor) return;

        let existe = directoresDisponibles.find(
            d => d.director.toLowerCase() === valor.toLowerCase()
        );

        if (!existe) {
            if (!tienePermiso('movie-permission-create')) {
                alert('No tenés permiso para crear directores.');
                return;
            }
            try {
                const nuevoDirector = await crearDirector({ director: valor });
                setDirectoresDisponibles(prev => [...prev, nuevoDirector]);
                existe = nuevoDirector;
            } catch (error) {
                alert("Error al guardar director en la base de datos: " + error.message);
                return;
            }
        }

        if (existe && !directoresSeleccionados.includes(existe.director)) {
            setDirectoresSeleccionados(prev => [...prev, existe.director]);
        }

        setInputDirector('');
    };

    const agregarActor = async (e) => {
        e?.preventDefault();
        const valor = inputActor.trim();
        if (!valor) return;

        let existe = actoresDisponibles.find(
            a => a.actor.toLowerCase() === valor.toLowerCase()
        );

        if (!existe) {
            if (!tienePermiso('movie-permission-create')) {
                alert('No tenés permiso para crear actores.');
                return;
            }
            try {
                const nuevoActor = await crearActor({ actor: valor });
                setActoresDisponibles(prev => [...prev, nuevoActor]);
                existe = nuevoActor;
            } catch (error) {
                alert("Error al guardar actor en la base de datos: " + error.message);
                return;
            }
        }

        if (existe && !actoresSeleccionados.includes(existe.actor)) {
            setActoresSeleccionados(prev => [...prev, existe.actor]);
        }

        setInputActor('');
    };

    const seleccionarDisponibleDirector = (nombre) => {
        if (!directoresSeleccionados.includes(nombre)) {
            setDirectoresSeleccionados(prev => [...prev, nombre]);
        }
    };

    const seleccionarDisponibleActor = (nombre) => {
        if (!actoresSeleccionados.includes(nombre)) {
            setActoresSeleccionados(prev => [...prev, nombre]);
        }
    };

    const quitarDirectorDePelicula = (nombre) => {
        setDirectoresSeleccionados(prev => prev.filter(d => d !== nombre));
    };

    const quitarActorDePelicula = (nombre) => {
        setActoresSeleccionados(prev => prev.filter(a => a !== nombre));
    };

    const eliminarDirectorDelSistema = async (id, nombre) => {
        if (window.confirm(`¿Eliminar a "${nombre}" permanentemente de la base de datos?`)) {
            try {
                await eliminarDirector(id);
                setDirectoresDisponibles(prev => prev.filter(d => d.idDirector !== id));
                setDirectoresSeleccionados(prev => prev.filter(d => d !== nombre));
            } catch (error) {
                alert("Error al eliminar el director: " + error.message);
            }
        }
    };

    const eliminarActorDelSistema = async (id, nombre) => {
        if (window.confirm(`¿Eliminar a "${nombre}" permanentemente de la base de datos?`)) {
            try {
                await eliminarActor(id);
                setActoresDisponibles(prev => prev.filter(a => a.idActor !== id));
                setActoresSeleccionados(prev => prev.filter(a => a !== nombre));
            } catch (error) {
                alert("Error al eliminar el actor: " + error.message);
            }
        }
    };

    // --- ENVÍO DEL FORMULARIO COMPLETO ---
    const enviarPelicula = async () => {
        if (!titulo.trim()) {
            alert("El título es obligatorio");
            return;
        }

        const datosPelicula = {
            titulo: titulo.trim(),
            precio: precio && !isNaN(precio) ? parseFloat(precio) : 0,
            fechaSalida: fechaSalida ? fechaSalida : null,
            sinopsis: sinopsis.trim(),
            formato: formato ? formato : null,
            genero: genero ? genero : null,
            condicion: condicion ? condicion : null,
            stock: stock && !isNaN(stock) ? parseInt(stock) : 0,
            imagenGrande: imagenPrincipal,
            imagenChica: imagenListado,
            directores: directoresSeleccionados
                .filter(d => d && d.trim() !== '')
                .map(d => ({ director: d.trim() })),
            actores: actoresSeleccionados
                .filter(a => a && a.trim() !== '')
                .map(a => ({ actor: a.trim() }))
        };

        const idPeliculaActual = peliculaInicial?.idPelicula || peliculaInicial?.id;

        try {
            if (idPeliculaActual) {
                await actualizarPelicula(idPeliculaActual, datosPelicula);
            } else {
                await crearPelicula(datosPelicula);
            }

            setMostrarConfirmacion(false);
            alert(mensajeExito);
            navigate('/admin');
        } catch (error) {
            alert("Error al guardar la película: " + error.message);
            setMostrarConfirmacion(false);
        }
    };

    return (
        <div className="pelicula-form-layout">
            {/* IMÁGENES */}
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
                        onChange={async (e) => {
                            const archivo = e.target.files[0];
                            if (archivo) {
                                try {
                                    const base64 = await convertirABase64(archivo);
                                    setImagenPrincipal(base64);
                                } catch (err) {
                                    console.error("Error al leer archivo:", err);
                                }
                            }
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
                        onChange={async (e) => {
                            const archivo = e.target.files[0];
                            if (archivo) {
                                try {
                                    const base64 = await convertirABase64(archivo);
                                    setImagenListado(base64);
                                } catch (err) {
                                    console.error("Error al leer archivo:", err);
                                }
                            }
                        }}
                    />
                </label>
            </section>

            {/* FORMULARIO */}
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
                            <option value="BlueRay">Blu-Ray</option>
                            <option value="DVD">DVD</option>
                            <option value="VHS">VHS</option>
                        </select>
                    </div>

                    <div className="campo-atributo genero">
                        <label htmlFor="genero">Género</label>
                        <select id="genero" value={genero} onChange={(e) => setGenero(e.target.value)}>
                            <option value="" disabled hidden>Seleccionar</option>
                            <option value="Accion">Acción</option>
                            <option value="Aventuras">Aventuras</option>
                            <option value="Ciencia_Ficcion">Ciencia ficción</option>
                            <option value="Comedia">Comedia</option>
                            <option value="Drama">Drama</option>
                            <option value="Romance">Romance</option>
                            <option value="Terror">Terror</option>
                            <option value="Western">Western</option>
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

                            <div className="directores-bloque">
                                <div className="etiquetas-container">
                                    {directoresSeleccionados.map((d, index) => (
                                        <span key={index} className="etiqueta-chip">
                                            {d}
                                            <button
                                                type="button"
                                                title="Quitar de esta película"
                                                onClick={() => quitarDirectorDePelicula(d)}
                                            >
                                                ×
                                            </button>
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
                                        {directoresDisponibles.map((disp) => (
                                            <option key={disp.idDirector} value={disp.director} />
                                        ))}
                                    </datalist>
                                    {tienePermiso('movie-permission-create') && (
                                        <button type="button" className="btn-agregar-chico" onClick={agregarDirector}>+</button>
                                    )}
                                </div>

                                {directoresDisponibles.length > 0 && (
                                    <div className="sugerencias-disponibles">
                                        <small className="titulo-disponibles">Registrados en BD:</small>
                                        <div className="lista-disponibles">
                                            {directoresDisponibles.map((d) => (
                                                <span key={d.idDirector} className="chip-disponible">
                                                    <button
                                                        type="button"
                                                        className="btn-chip-add"
                                                        onClick={() => seleccionarDisponibleDirector(d.director)}
                                                    >
                                                        + {d.director}
                                                    </button>
                                                    {tienePermiso('movie-permission-delete') && (
                                                        <button
                                                            type="button"
                                                            className="btn-chip-delete"
                                                            title="Eliminar de la BD permanentemente"
                                                            onClick={() => eliminarDirectorDelSistema(d.idDirector, d.director)}
                                                        >
                                                            🗑
                                                        </button>
                                                    )}
                                                </span>
                                            ))}
                                        </div>
                                    </div>
                                )}
                            </div>
                        </div>

                        {/* SECCIÓN ELENCO */}
                        <div className="campo-ficha">
                            <label>Elenco</label>

                            <div className="elenco-bloque">
                                <div className="etiquetas-container">
                                    {actoresSeleccionados.map((a, index) => (
                                        <span key={index} className="etiqueta-chip">
                                            {a}
                                            <button
                                                type="button"
                                                title="Quitar de esta película"
                                                onClick={() => quitarActorDePelicula(a)}
                                            >
                                                ×
                                            </button>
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
                                        {actoresDisponibles.map((disp) => (
                                            <option key={disp.idActor} value={disp.actor} />
                                        ))}
                                    </datalist>
                                    {tienePermiso('movie-permission-create') && (
                                        <button type="button" className="btn-agregar-chico" onClick={agregarActor}>+</button>
                                    )}
                                </div>

                                {actoresDisponibles.length > 0 && (
                                    <div className="sugerencias-disponibles">
                                        <small className="titulo-disponibles">Registrados en BD:</small>
                                        <div className="lista-disponibles">
                                            {actoresDisponibles.map((a) => (
                                                <span key={a.idActor} className="chip-disponible">
                                                    <button
                                                        type="button"
                                                        className="btn-chip-add"
                                                        onClick={() => seleccionarDisponibleActor(a.actor)}
                                                    >
                                                        + {a.actor}
                                                    </button>
                                                    {tienePermiso('movie-permission-delete') && (
                                                        <button
                                                            type="button"
                                                            className="btn-chip-delete"
                                                            title="Eliminar de la BD permanentemente"
                                                            onClick={() => eliminarActorDelSistema(a.idActor, a.actor)}
                                                        >
                                                            🗑
                                                        </button>
                                                    )}
                                                </span>
                                            ))}
                                        </div>
                                    </div>
                                )}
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