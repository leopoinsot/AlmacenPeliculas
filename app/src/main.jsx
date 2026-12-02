import React from 'react';
import ReactDOM from 'react-dom/client';

import App from './App.jsx';
import { AuthProvider } from './auth/AuthContext.jsx';
import { initializeKeycloak } from './auth/keycloak.js';
import { CarritoProvider } from './componentes/CarritoContext.jsx';

function renderApplication() {
    ReactDOM.createRoot(document.getElementById('root')).render(
        <React.StrictMode>
            <AuthProvider>
                <CarritoProvider>
                    <App />
                </CarritoProvider>
            </AuthProvider>
        </React.StrictMode>
    );
}

initializeKeycloak().then(renderApplication, renderApplication);