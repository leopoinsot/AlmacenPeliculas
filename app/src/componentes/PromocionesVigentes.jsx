import { useEffect, useState } from 'react';
import { obtenerDescuentosPublicados } from '../services/DescuentosServices.js';
import '../styles/PromocionesVigentes.css';

function fecha(value) {
    if (!value) return 'Sin fecha';
    return new Date(value).toLocaleString('es-AR', {
        dateStyle: 'medium',
        timeStyle: 'short'
    });
}

export default function PromocionesVigentes() {
    const [descuentos, setDescuentos] = useState([]);
    const [error, setError] = useState(null);
    const [cargando, setCargando] = useState(true);

    useEffect(() => {
        let activo = true;
        obtenerDescuentosPublicados()
            .then((datos) => {
                if (activo) setDescuentos(Array.isArray(datos) ? datos : []);
            })
            .catch((err) => {
                if (activo) setError(err.message || 'No se pudieron cargar las promociones.');
            })
            .finally(() => {
                if (activo) setCargando(false);
            });
        return () => {
            activo = false;
        };
    }, []);

    return (
        <section className="promociones-vigentes" aria-labelledby="promociones-titulo">
            <div className="promociones-encabezado">
                <span aria-hidden="true">✦</span>
                <div>
                    <h2 id="promociones-titulo">Promociones vigentes</h2>
                    <p>Descuentos disponibles para tu próxima compra.</p>
                </div>
            </div>
            {cargando && <p className="promociones-estado">Consultando promociones...</p>}
            {error && <p className="promociones-error" role="alert">{error}</p>}
            {!cargando && !error && descuentos.length === 0 && (
                <p className="promociones-estado">No hay promociones vigentes por el momento.</p>
            )}
            {descuentos.length > 0 && (
                <div className="promociones-lista">
                    {descuentos.map((descuento) => (
                        <article className="promocion-item" key={descuento.idDescuento}>
                            <strong>{Number(descuento.porcentaje).toLocaleString('es-AR')}% OFF</strong>
                            <span>
                                {`Aplicable a la película #${descuento.peliculaId}`}
                            </span>
                            <small>
                                Vigencia: {fecha(descuento.fechaInicio)} – {fecha(descuento.fechaFin)}
                            </small>
                        </article>
                    ))}
                </div>
            )}
        </section>
    );
}
