const API_URL = 'http://127.0.0.1:8080/peliculas';

async function procesarRespuesta(respuesta) {
    if (!respuesta.ok) {
        const detalle = await respuesta.text();

        throw new Error(
            detalle || `Error HTTP: ${respuesta.status}`
        );
    }

    // El backend responde 204 No Content al eliminar.
    if (respuesta.status === 204) {
        return null;
    }

    return respuesta.json();
}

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
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify(pelicula)
    });

    return procesarRespuesta(respuesta);
}

export async function actualizarPelicula(id, pelicula) {
    const respuesta = await fetch(`${API_URL}/${id}`, {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json'
        },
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