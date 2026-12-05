UPDATE descuentos
SET porcentaje = 0, publicado = false
WHERE porcentaje IS NULL;
