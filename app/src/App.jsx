import { BrowserRouter, Routes, Route } from 'react-router-dom';
import CatalogoDePeliculas from './pages/CatalogoDePeliculas.jsx';
import AltaPelicula from './pages/AltaDePelicula.jsx';
import GestionDePeliculas from './pages/GestionDePeliculas.jsx';
import ModificarPelicula from './pages/ModificarPelicula.jsx';
import DetalleDePelicula from './pages/DetalleDePelicula.jsx';

import Navbar from './componentes/Navbar.jsx';
import './styles/App.css';

function App() {
    return (
        <BrowserRouter>
            <div className="app">
                <Navbar />
                <Routes>
                    <Route path="/" element={<CatalogoDePeliculas />} />
                    <Route path="/admin" element={<GestionDePeliculas />} />
                    <Route path="/admin/nueva" element={<AltaPelicula />} />
                    <Route path="/admin/editar/:id" element={<ModificarPelicula />} />
                    <Route path="/pelicula/:id" element={<DetalleDePelicula />} />
                </Routes>
            </div>
        </BrowserRouter>
    );
}

export default App;
