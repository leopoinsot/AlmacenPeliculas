import { useEffect } from 'react';
import { NavLink } from 'react-router-dom';

import { useCarrito } from './CarritoContext.jsx';

import '../styles/navbar.css';

export default function Navbar() {
    const {
        cantidadItems,
        actualizarCantidadCarrito
    } = useCarrito();

    const ID_CLIENTE_FIJO = 1;

    useEffect(() => {
        actualizarCantidadCarrito(ID_CLIENTE_FIJO);
    }, [actualizarCantidadCarrito]);

    return (
        <nav className="navbar">

            <div className="navbar-logo">
                <span className="logo-contra">CONTRA</span>
                <span className="logo-cine">CINE</span>
            </div>

            <div className="navbar-links">

                <NavLink to="/">
                    Catálogo
                </NavLink>

                <NavLink to="/admin">
                    Administración
                </NavLink>

                <NavLink
                    to="/carrito"
                    className="navbar-carrito-link"
                >
                    🛒 Carrito{' '}

                    <span className="carrito-badge">
                        {cantidadItems}
                    </span>
                </NavLink>

            </div>

        </nav>
    );
}