package org.unrn.peliculas.model;

public enum CheckoutState {
    RECEIVED,
    PREPARED,
    PENDING_STOCK_CONFIRMATION,
    CONFIRMED,
    FAILED,
    EXPIRED
}
