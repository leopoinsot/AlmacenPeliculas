import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import CatalogoDePeliculas from './pages/CatalogoDePeliculas.jsx';
import AltaPelicula from './pages/AltaDePelicula.jsx';
import GestionDePeliculas from './pages/GestionDePeliculas.jsx';
import ModificarPelicula from './pages/ModificarPelicula.jsx';
import DetalleDePelicula from './pages/DetalleDePelicula.jsx';
import CarritoDeCompras from './pages/CarritoDeCompras.jsx';
import GestionDeDescuentos from './pages/GestionDeDescuentos.jsx';
import MisCompras from './pages/MisCompras.jsx';

import Navbar from './componentes/NavBar.jsx';
import RequirePermission from './auth/RequirePermission.jsx';
import './styles/App.css';

function App() {
    return (
        <BrowserRouter>
            <div className="app">
                <Navbar />
                <Routes>
                    <Route path="/" element={<CatalogoDePeliculas />} />
                    <Route path="/admin" element={
                        <RequirePermission permission="movie-permission-read"><GestionDePeliculas /></RequirePermission>
                    } />
                    <Route path="/admin/nueva" element={
                        <RequirePermission permissions={['movie-permission-read', 'movie-permission-create']}>
                            <AltaPelicula />
                        </RequirePermission>
                    } />
                    <Route path="/admin/editar/:id" element={
                        <RequirePermission permissions={['movie-permission-read', 'movie-permission-update']}>
                            <ModificarPelicula />
                        </RequirePermission>
                    } />
                    <Route path="/admin/descuentos" element={
                        <RequirePermission permission="movie-permission-read">
                            <GestionDeDescuentos />
                        </RequirePermission>
                    } />
                    <Route path="/carrito" element={
                        <RequirePermission permission="cart-permission-read"><CarritoDeCompras /></RequirePermission>
                    } />
                    <Route path="/mis-compras" element={
                        <RequirePermission roles={['carrito:cliente']}>
                            <MisCompras />
                        </RequirePermission>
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