import { API_BASE_URL, apiFetch } from './apiFetch.js';
import { procesarRespuesta } from './respuestaApi.js';

const API_URL = `${API_BASE_URL}/ratings/peliculas`;

export async function obtenerRatingsDePelicula(peliculaId) {
    const respuesta = await apiFetch(`${API_URL}/${peliculaId}`, {}, true);
    return procesarRespuesta(respuesta);
}

export async function crearRating(peliculaId, rating) {
    const respuesta = await apiFetch(`${API_URL}/${peliculaId}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(rating)
    }, true);
    return procesarRespuesta(respuesta);
}
