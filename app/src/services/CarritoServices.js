import { apiFetch } from './apiFetch.js';

const API_URL = `${import.meta.env.VITE_API_URL || 'http://127.0.0.1:8080'}/carrito`;

async function procesarRespuesta(respuesta) {
    if (!respuesta.ok) {
        const detalle = await respuesta.text();
        throw new Error(detalle || `Error HTTP: ${respuesta.status}`);
    }
    if (respuesta.status === 204) {
        return null;
    }

    // Leemos la respuesta como texto primero para evitar errores si el cuerpo viene vacío
    const texto = await respuesta.text();
    return texto ? JSON.parse(texto) : null;
}

export async function obtenerCarrito() {
    const respuesta = await apiFetch(API_URL, {}, true);
    return procesarRespuesta(respuesta);
}

export async function agregarAlCarrito(idPelicula) {
    const respuesta = await apiFetch(`${API_URL}/agregar/${idPelicula}`, {
        method: 'POST'
    }, true);
    return procesarRespuesta(respuesta);
}

export async function eliminarProductoDelCarrito(idItemCarrito) {
    const respuesta = await apiFetch(`${API_URL}/items/${idItemCarrito}`, {
        method: 'DELETE'
    }, true);
    return procesarRespuesta(respuesta);
}

export async function obtenerCantidadProductos() {
    const respuesta = await apiFetch(`${API_URL}/cantidad`, {}, true);
    return procesarRespuesta(respuesta);
}

export async function obtenerSumaTotal() {
    const respuesta = await apiFetch(`${API_URL}/total`, {}, true);
    return procesarRespuesta(respuesta);
}

export async function realizarCompra() {
    const respuesta = await apiFetch(`${API_URL}/comprar`, {
        method: 'POST'
    }, true);
    return procesarRespuesta(respuesta);
}