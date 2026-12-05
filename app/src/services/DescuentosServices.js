import { API_BASE_URL, apiFetch } from './apiFetch.js';
import { procesarRespuesta } from './respuestaApi.js';

const API_URL = `${API_BASE_URL}/descuentos`;

export async function obtenerDescuentosPublicados() {
    const respuesta = await apiFetch(`${API_URL}/publicados`, { method: 'GET' }, false);
    return procesarRespuesta(respuesta);
}

export async function obtenerDescuentosVigentes(peliculaIds) {
    const parametros = new URLSearchParams();
    peliculaIds.forEach((id) => parametros.append('peliculaIds', id));
    const respuesta = await apiFetch(`${API_URL}/vigentes?${parametros}`, {}, true);
    return procesarRespuesta(respuesta);
}

export async function obtenerTodosLosDescuentos() {
    const respuesta = await apiFetch(API_URL, {}, true);
    return procesarRespuesta(respuesta);
}

export async function crearDescuento(descuento) {
    const respuesta = await apiFetch(API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(descuento)
    }, true);
    return procesarRespuesta(respuesta);
}

export async function actualizarDescuento(id, descuento) {
    const respuesta = await apiFetch(`${API_URL}/${id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(descuento)
    }, true);
    return procesarRespuesta(respuesta);
}

export async function alternarPublicacionDescuento(id) {
    const respuesta = await apiFetch(`${API_URL}/${id}/publicar`, { method: 'POST' }, true);
    return procesarRespuesta(respuesta);
}

export async function eliminarDescuento(id) {
    const respuesta = await apiFetch(`${API_URL}/${id}`, { method: 'DELETE' }, true);
    return procesarRespuesta(respuesta);
}
