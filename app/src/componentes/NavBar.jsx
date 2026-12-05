import { useEffect } from 'react';
import { NavLink } from 'react-router-dom';

import { useCarrito } from './CarritoContext.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

import '../styles/navbar.css';

export default function Navbar() {
    const { cantidadItems, actualizarCantidadCarrito } = useCarrito();
    const {
        autenticado,
        inicializado,
        error,
        usuario,
        roles,
        tieneRol,
        tienePermiso,
        iniciarSesion,
        cerrarSesion
    } = useAuth();

    useEffect(() => {
        if (autenticado && tieneRol('carrito:cliente')) {
            actualizarCantidadCarrito();
        }
    }, [autenticado, tieneRol, actualizarCantidadCarrito]);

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

                {autenticado && tienePermiso('movie-permission-read') && (
                    <NavLink to="/admin">Administración</NavLink>
                )}

                {autenticado && tienePermiso('movie-permission-read') && (
                    <NavLink to="/admin/descuentos">Descuentos</NavLink>
                )}

                {autenticado && tieneRol('carrito:cliente') && (
                    <NavLink to="/mis-compras">Mis Compras</NavLink>
                )}

                {autenticado && tienePermiso('cart-permission-read') && (
                    <NavLink to="/carrito" className="navbar-carrito-link">
                        🛒 Carrito{' '}

                        <span className="carrito-badge">{cantidadItems}</span>
                    </NavLink>
                )}

                {inicializado && autenticado && usuario && (
                    <span className="navbar-user" title={roles.join(', ')}>
                        {usuario}{tieneRol('catalogo:admin') ? ' · Administrador' : ''}
                    </span>
                )}

                {inicializado && (
                    autenticado
                        ? <button type="button" className="navbar-auth" onClick={cerrarSesion}>Cerrar sesión</button>
                        : <button type="button" className="navbar-auth" onClick={iniciarSesion}>Iniciar sesión</button>
                )}

                {error && <span className="navbar-auth-error">Keycloak no está disponible</span>}

            </div>

        </nav>
    );
}