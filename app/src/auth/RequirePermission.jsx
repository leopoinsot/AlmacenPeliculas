import { useAuth } from './AuthContext.jsx';

export default function RequirePermission({ permission, permissions, roles, children }) {
    const { inicializado, autenticado, error, tienePermiso, tieneRol, iniciarSesion } = useAuth();
    const requiredPermissions = permissions || (permission ? [permission] : []);
    const requiredRoles = roles || [];

    if (!inicializado) {
        return <main><p>Conectando con el servicio de autenticación...</p></main>;
    }

    if (error) {
        return <main><p>No se pudo conectar con Keycloak. Verificá que esté iniciado.</p></main>;
    }

    if (!autenticado) {
        return (
            <main>
                <p>Iniciá sesión para acceder a esta sección.</p>
                <button type="button" onClick={iniciarSesion}>Iniciar sesión</button>
            </main>
        );
    }

    if (!requiredPermissions.every(tienePermiso) || !requiredRoles.every(tieneRol)) {
        return <main><p>No tenés permisos para acceder a esta sección.</p></main>;
    }

    return children;
}
