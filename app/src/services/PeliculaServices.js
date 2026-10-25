const API_URL = 'http://127.0.0.1:8080/peliculas';

async function procesarRespuesta(respuesta) {
    if (!respuesta.ok) {
        const detalle = await respuesta.text();
        throw new Error(detalle || `Error HTTP: ${respuesta.status}`);
    }

    if (respuesta.status === 204) {
        return null;
    }

    return respuesta.json();
}

// --- PELÍCULAS ---

export async function obtenerPeliculas(page = 0) {
    const respuesta = await fetch(`${API_URL}?page=${page}`);
    return procesarRespuesta(respuesta);
}

export async function obtenerPeliculaPorId(id) {
    const respuesta = await fetch(`${API_URL}/${id}`);
    return procesarRespuesta(respuesta);
}

export async function crearPelicula(pelicula) {
    const respuesta = await fetch(API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(pelicula)
    });
    return procesarRespuesta(respuesta);
}

export async function actualizarPelicula(id, pelicula) {
    const respuesta = await fetch(`${API_URL}/${id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(pelicula)
    });
    return procesarRespuesta(respuesta);
}

export async function eliminarPelicula(id) {
    const respuesta = await fetch(`${API_URL}/${id}`, {
        method: 'DELETE'
    });
    return procesarRespuesta(respuesta);
}

// --- ACTORES ---

export async function obtenerActores() {
    const respuesta = await fetch(`${API_URL}/actores`);
    return procesarRespuesta(respuesta);
}

export async function crearActor(actor) {
    const respuesta = await fetch(`${API_URL}/actores`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(actor)
    });
    return procesarRespuesta(respuesta);
}

export async function eliminarActor(id) {
    const respuesta = await fetch(`${API_URL}/actores/${id}`, {
        method: 'DELETE'
    });
    return procesarRespuesta(respuesta);
}

// --- DIRECTORES ---

export async function obtenerDirectores() {
    const respuesta = await fetch(`${API_URL}/directores`);
    return procesarRespuesta(respuesta);
}

export async function crearDirector(director) {
    const respuesta = await fetch(`${API_URL}/directores`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(director)
    });
    return procesarRespuesta(respuesta);
}

export async function eliminarDirector(id) {
    const respuesta = await fetch(`${API_URL}/directores/${id}`, {
        method: 'DELETE'
    });
    return procesarRespuesta(respuesta);
}