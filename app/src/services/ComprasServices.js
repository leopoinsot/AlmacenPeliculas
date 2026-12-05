import { API_BASE_URL, apiFetch } from './apiFetch.js';
import { procesarRespuesta } from './respuestaApi.js';

export async function obtenerHistorialDeCompras() {
    const respuesta = await apiFetch(`${API_BASE_URL}/compras`, {}, true);
    return procesarRespuesta(respuesta);
}
