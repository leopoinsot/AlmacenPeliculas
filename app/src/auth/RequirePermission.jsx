import { useAuth } from './AuthContext.jsx';

export default function RequirePermission({ permission, permissions, children }) {
    const { inicializado, autenticado, error, tienePermiso, iniciarSesion } = useAuth();
    const requiredPermissions = permissions || [permission];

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

    if (!requiredPermissions.every(tienePermiso)) {
        return <main><p>No tenés permisos para acceder a esta sección.</p></main>;
    }

    return children;
}
