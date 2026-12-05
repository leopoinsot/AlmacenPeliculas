import { useCallback, useEffect, useState } from 'react';
import {
    actualizarDescuento,
    alternarPublicacionDescuento,
    crearDescuento,
    eliminarDescuento,
    obtenerTodosLosDescuentos
} from '../services/DescuentosServices.js';
import { obtenerPeliculas } from '../services/PeliculaServices.js';
import { useAuth } from '../auth/AuthContext.jsx';
import '../styles/GestionDeDescuentos.css';

const formularioInicial = {
    peliculaId: '',
    fechaInicio: '',
    fechaFin: '',
    porcentaje: ''
};

function mostrarFecha(value) {
    return value ? new Date(value).toLocaleString('es-AR') : '—';
}

function mostrarMonto(value) {
    return Number(value || 0).toLocaleString('es-AR', {
        style: 'currency',
        currency: 'ARS'
    });
}

export default function GestionDeDescuentos() {
    const { tienePermiso } = useAuth();
    const [descuentos, setDescuentos] = useState([]);
    const [peliculas, setPeliculas] = useState([]);
    const [formulario, setFormulario] = useState(formularioInicial);
    const [descuentoEditando, setDescuentoEditando] = useState(null);
    const [cargando, setCargando] = useState(true);
    const [guardando, setGuardando] = useState(false);
    const [procesandoId, setProcesandoId] = useState(null);
    const [error, setError] = useState(null);
    const [mensaje, setMensaje] = useState(null);

    const cargarDescuentos = useCallback(async () => {
        setCargando(true);
        setError(null);
        try {
            const datos = await obtenerTodosLosDescuentos();
            setDescuentos(Array.isArray(datos) ? datos : []);
        } catch (err) {
            setError(err.message || 'No se pudieron cargar los descuentos.');
        } finally {
            setCargando(false);
        }
    }, []);

    useEffect(() => {
        cargarDescuentos();
    }, [cargarDescuentos]);

    useEffect(() => {
        let activo = true;
        obtenerPeliculas(0)
            .then((datos) => {
                if (!activo) return;
                const lista = Array.isArray(datos) ? datos : datos?.content;
                setPeliculas(Array.isArray(lista) ? lista : []);
            })
            .catch((err) => {
                if (activo) setError(err.message || 'No se pudieron cargar las películas.');
            });
        return () => {
            activo = false;
        };
    }, []);

    const actualizarCampo = (event) => {
        const { name, value } = event.target;
        setFormulario((actual) => ({
            ...actual,
            [name]: value
        }));
    };

    const manejarGuardar = async (event) => {
        event.preventDefault();
        setError(null);
        setMensaje(null);
        const porcentaje = Number(formulario.porcentaje);
        if (!Number.isFinite(porcentaje) || porcentaje < 1 || porcentaje > 100) {
            setError('El porcentaje debe estar entre 1 y 100.');
            return;
        }
        if (!formulario.peliculaId || !formulario.fechaInicio || !formulario.fechaFin
                || formulario.fechaFin < formulario.fechaInicio) {
            setError('La fecha de fin debe ser igual o posterior a la fecha de inicio.');
            return;
        }

        try {
            setGuardando(true);
            const datos = {
                peliculaId: Number(formulario.peliculaId),
                porcentaje,
                fechaInicio: `${formulario.fechaInicio}T00:00:00`,
                fechaFin: `${formulario.fechaFin}T23:59:59`
            };
            if (descuentoEditando == null) {
                await crearDescuento(datos);
                setMensaje('El descuento se creó como borrador.');
            } else {
                await actualizarDescuento(descuentoEditando, datos);
                setMensaje('El descuento se actualizó correctamente.');
            }
            setFormulario(formularioInicial);
            setDescuentoEditando(null);
            await cargarDescuentos();
        } catch (err) {
            setError(err.message || 'No se pudo guardar el descuento.');
        } finally {
            setGuardando(false);
        }
    };

    const manejarEditar = (descuento) => {
        setDescuentoEditando(descuento.idDescuento);
        setFormulario({
            peliculaId: String(descuento.peliculaId),
            fechaInicio: descuento.fechaInicio?.slice(0, 10) || '',
            fechaFin: descuento.fechaFin?.slice(0, 10) || '',
            porcentaje: String(descuento.porcentaje ?? '')
        });
        setError(null);
        setMensaje(null);
    };

    const cancelarEdicion = () => {
        setDescuentoEditando(null);
        setFormulario(formularioInicial);
    };

    const manejarAlternarPublicacion = async (descuento) => {
        setError(null);
        setMensaje(null);
        try {
            setProcesandoId(descuento.idDescuento);
            const actualizado = await alternarPublicacionDescuento(descuento.idDescuento);
            setDescuentos((actuales) => actuales.map((item) =>
                item.idDescuento === actualizado.idDescuento ? actualizado : item
            ));
            setMensaje(actualizado.publicado
                ? 'El descuento se publicó correctamente.'
                : 'El descuento se despublicó correctamente.');
        } catch (err) {
            setError(err.message || 'No se pudo cambiar el estado del descuento.');
        } finally {
            setProcesandoId(null);
        }
    };

    const manejarEliminar = async (descuento) => {
        if (!window.confirm(`¿Eliminar el descuento #${descuento.idDescuento}?`)) return;
        setError(null);
        setMensaje(null);
        try {
            setProcesandoId(descuento.idDescuento);
            await eliminarDescuento(descuento.idDescuento);
            setDescuentos((actuales) => actuales.filter(
                (item) => item.idDescuento !== descuento.idDescuento
            ));
            setMensaje('El descuento se eliminó correctamente.');
        } catch (err) {
            setError(err.message || 'No se pudo eliminar el descuento.');
        } finally {
            setProcesandoId(null);
        }
    };

    return (
        <main className="descuentos-admin-page">
            <header className="descuentos-admin-header">
                <div>
                    <h1>Administración de descuentos</h1>
                    <p>Administrá promociones porcentuales por película.</p>
                </div>
            </header>

            {error && <p className="descuentos-alerta descuentos-alerta-error" role="alert">{error}</p>}
            {mensaje && <p className="descuentos-alerta descuentos-alerta-ok" role="status">{mensaje}</p>}

            {(tienePermiso('movie-permission-create')
                || (descuentoEditando != null && tienePermiso('movie-permission-update'))) && (
                <section className="descuento-form-card">
                    <h2>{descuentoEditando == null ? 'Crear descuento' : `Editar descuento #${descuentoEditando}`}</h2>
                    <form onSubmit={manejarGuardar}>
                        <label>
                            Película
                            <select
                                name="peliculaId"
                                value={formulario.peliculaId}
                                onChange={actualizarCampo}
                                required
                            >
                                <option value="" disabled>Elegí una película</option>
                                {peliculas.map((pelicula) => {
                                    const id = pelicula.id ?? pelicula.idPelicula;
                                    return (
                                        <option key={id} value={id}>
                                            {pelicula.titulo} · {pelicula.formato || 'Sin formato'} · {mostrarMonto(pelicula.precio)}
                                        </option>
                                    );
                                })}
                            </select>
                        </label>
                        <label>
                            Fecha de inicio
                            <input
                                type="date"
                                name="fechaInicio"
                                value={formulario.fechaInicio}
                                onChange={actualizarCampo}
                                required
                                className="descuento-fecha"
                            />
                        </label>
                        <label>
                            Fecha de fin
                            <input
                                type="date"
                                name="fechaFin"
                                value={formulario.fechaFin}
                                onChange={actualizarCampo}
                                required
                                className="descuento-fecha"
                            />
                        </label>
                        <label>
                            Porcentaje de descuento (%)
                            <input
                                type="number"
                                name="porcentaje"
                                min="1"
                                max="100"
                                step="0.01"
                                value={formulario.porcentaje}
                                onChange={actualizarCampo}
                                required
                            />
                        </label>
                        <button type="submit" disabled={guardando}>
                            {guardando ? 'Guardando...' : descuentoEditando == null ? 'Crear descuento' : 'Guardar cambios'}
                        </button>
                        {descuentoEditando != null && (
                            <button type="button" className="descuento-cancelar" onClick={cancelarEdicion}>
                                Cancelar edición
                            </button>
                        )}
                    </form>
                </section>
            )}

            <section className="descuentos-listado">
                <h2>Descuentos registrados</h2>
                {cargando && <p>Cargando descuentos...</p>}
                {!cargando && !error && descuentos.length === 0 && (
                    <p>Todavía no hay descuentos registrados.</p>
                )}
                {!cargando && descuentos.length > 0 && (
                    <div className="descuentos-tabla-wrap">
                        <table>
                            <thead>
                                <tr>
                                    <th>Aplicación</th>
                                    <th>Vigencia</th>
                                    <th>Descuento</th>
                                    <th>Estado</th>
                                    <th>Acciones</th>
                                </tr>
                            </thead>
                            <tbody>
                                {descuentos.map((descuento) => (
                                    <tr key={descuento.idDescuento}>
                                        <td>
                                            {peliculas.find((pelicula) =>
                                                String(pelicula.id ?? pelicula.idPelicula) === String(descuento.peliculaId)
                                            )?.titulo || `Película #${descuento.peliculaId}`}
                                        </td>
                                        <td>
                                            {mostrarFecha(descuento.fechaInicio)}
                                            <br />
                                            {mostrarFecha(descuento.fechaFin)}
                                        </td>
                                        <td>{Number(descuento.porcentaje).toLocaleString('es-AR')}% OFF</td>
                                        <td>{descuento.publicado ? 'Publicado' : 'Borrador'}</td>
                                        <td>
                                            {tienePermiso('movie-permission-update') && (
                                                <div className="descuento-acciones">
                                                    <button
                                                        type="button"
                                                        disabled={procesandoId === descuento.idDescuento}
                                                        onClick={() => manejarAlternarPublicacion(descuento)}
                                                    >
                                                        {descuento.publicado ? 'Despublicar' : 'Publicar'}
                                                    </button>
                                                    <button
                                                        type="button"
                                                        disabled={procesandoId === descuento.idDescuento}
                                                        onClick={() => manejarEditar(descuento)}
                                                    >
                                                        Editar
                                                    </button>
                                                </div>
                                            )}
                                            {tienePermiso('movie-permission-delete') && (
                                                <button
                                                    type="button"
                                                    className="descuento-eliminar"
                                                    disabled={procesandoId === descuento.idDescuento}
                                                    onClick={() => manejarEliminar(descuento)}
                                                >
                                                    {procesandoId === descuento.idDescuento
                                                        ? 'Eliminando...'
                                                        : 'Eliminar'}
                                                </button>
                                            )}
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
        </main>
    );
}
