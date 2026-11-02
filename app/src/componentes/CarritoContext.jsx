import {
    createContext,
    useContext,
    useState,
    useCallback,
    useRef
} from 'react';

import { obtenerCantidadProductos } from '../services/CarritoServices.js';

const CarritoContext = createContext(null);

export function CarritoProvider({ children }) {
    const [cantidadItems, actualizarEstadoCantidad] = useState(0);

    // Identifica la última actualización para evitar respuestas antiguas.
    const solicitudActual = useRef(0);

    const setCantidadItems = useCallback((cantidad) => {
        solicitudActual.current += 1;

        const cantidadNumerica = Number(cantidad);

        actualizarEstadoCantidad(
            Number.isFinite(cantidadNumerica)
                ? Math.max(0, cantidadNumerica)
                : 0
        );
    }, []);

    const actualizarCantidadCarrito = useCallback(async (clienteId) => {
        const solicitud = ++solicitudActual.current;

        try {
            const respuesta = await obtenerCantidadProductos(clienteId);

            const cantidad = Number(
                typeof respuesta === 'object' && respuesta !== null
                    ? respuesta.cantidad ??
                    respuesta.total ??
                    respuesta.count
                    : respuesta
            );

            // Solo actualizamos si esta sigue siendo la última consulta.
            if (solicitud === solicitudActual.current) {
                actualizarEstadoCantidad(
                    Number.isFinite(cantidad)
                        ? Math.max(0, cantidad)
                        : 0
                );
            }
        } catch (error) {
            console.error(
                'Error al actualizar la cantidad del carrito:',
                error
            );
        }
    }, []);

    return (
        <CarritoContext.Provider
            value={{
                cantidadItems,
                setCantidadItems,
                actualizarCantidadCarrito
            }}
        >
            {children}
        </CarritoContext.Provider>
    );
}

export function useCarrito() {
    const contexto = useContext(CarritoContext);

    if (!contexto) {
        throw new Error(
            'useCarrito debe utilizarse dentro de CarritoProvider'
        );
    }

    return contexto;
}