import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import CatalogoDePeliculas from './pages/CatalogoDePeliculas.jsx';
import AltaPelicula from './pages/AltaDePelicula.jsx';
import GestionDePeliculas from './pages/GestionDePeliculas.jsx';
import ModificarPelicula from './pages/ModificarPelicula.jsx';
import DetalleDePelicula from './pages/DetalleDePelicula.jsx';
import CarritoDeCompras from './pages/CarritoDeCompras.jsx';

import Navbar from './componentes/Navbar.jsx';
import RequireRole from './auth/RequireRole.jsx';
import './styles/App.css';

function App() {
    return (
        <BrowserRouter>
            <div className="app">
                <Navbar />
                <Routes>
                    <Route path="/" element={<CatalogoDePeliculas />} />
                    <Route path="/admin" element={
                        <RequireRole role="catalogo:admin"><GestionDePeliculas /></RequireRole>
                    } />
                    <Route path="/admin/nueva" element={
                        <RequireRole role="catalogo:admin"><AltaPelicula /></RequireRole>
                    } />
                    <Route path="/admin/editar/:id" element={
                        <RequireRole role="catalogo:admin"><ModificarPelicula /></RequireRole>
                    } />
                    <Route path="/carrito" element={
                        <RequireRole role="carrito:cliente"><CarritoDeCompras /></RequireRole>
                    } />

                    {/* Ruta ajustada a plural para coincidir con MovieCard */}
                    <Route path="/peliculas/:id" element={<DetalleDePelicula />} />

                    {/* Redirección por si ingresan a /pelicula/:id en singular */}
                    <Route path="/pelicula/:id" element={<Navigate to="/peliculas/:id" replace />} />
                </Routes>
            </div>
        </BrowserRouter>
    );
}

export default App;