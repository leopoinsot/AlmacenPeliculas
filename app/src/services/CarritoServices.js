const API_URL = 'http://127.0.0.1:8080/carrito';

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

export async function obtenerCarrito(idCliente) {
    const respuesta = await fetch(`${API_URL}/${idCliente}`);
    return procesarRespuesta(respuesta);
}

export async function agregarAlCarrito(idCliente, idPelicula) {
    const respuesta = await fetch(`${API_URL}/${idCliente}/agregar/${idPelicula}`, {
        method: 'POST'
    });
    return procesarRespuesta(respuesta);
}

export async function eliminarProductoDelCarrito(idCliente, idItemCarrito) {
    const respuesta = await fetch(`${API_URL}/${idCliente}/items/${idItemCarrito}`, {
        method: 'DELETE'
    });
    return procesarRespuesta(respuesta);
}

export async function obtenerCantidadProductos(idCliente) {
    const respuesta = await fetch(`${API_URL}/${idCliente}/cantidad`);
    return procesarRespuesta(respuesta);
}

export async function obtenerSumaTotal(idCliente) {
    const respuesta = await fetch(`${API_URL}/${idCliente}/total`);
    return procesarRespuesta(respuesta);
}

export async function realizarCompra(idCliente) {
    const respuesta = await fetch(`${API_URL}/${idCliente}/comprar`, {
        method: 'POST'
    });
    return procesarRespuesta(respuesta);
}