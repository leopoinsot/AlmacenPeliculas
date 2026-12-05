export class ApiServiceError extends Error {
    constructor(status, message) {
        super(message);
        this.name = 'ApiServiceError';
        this.status = status;
    }
}

export async function procesarRespuesta(respuesta) {
    if (!respuesta.ok) {
        const body = await respuesta.text();
        let message = body;
        try {
            const parsed = JSON.parse(body);
            message = parsed.message || parsed.detail || body;
        } catch {
            message = body;
        }
        throw new ApiServiceError(
            respuesta.status,
            message || `Error HTTP: ${respuesta.status}`
        );
    }

    if (respuesta.status === 204) {
        return null;
    }

    const text = await respuesta.text();
    return text ? JSON.parse(text) : null;
}
