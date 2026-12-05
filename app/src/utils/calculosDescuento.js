export function calcularImporteDescuento(precio, porcentaje) {
    const precioEnCentavos = Math.max(0, Math.round(Number(precio || 0) * 100));
    const porcentajeNumerico = Number(porcentaje);
    if (!Number.isFinite(porcentajeNumerico) || porcentajeNumerico <= 0 || porcentajeNumerico > 100) {
        return 0;
    }

    return Math.min(precioEnCentavos, Math.round(precioEnCentavos * porcentajeNumerico / 100)) / 100;
}

export function calcularPrecioConDescuento(precio, porcentaje) {
    return Math.max(0, Number(precio || 0) - calcularImporteDescuento(precio, porcentaje));
}
