import { NavLink } from 'react-router-dom';
import '../styles/navbar.css';

function Navbar() {
    return (
        <nav className="navbar">
            <div className="navbar-logo">
                <span className="logo-contra">CONTRA</span>
                <span className="logo-cine">CINE</span>
            </div>

            <div className="navbar-links">
                <NavLink to="/">Peliculas</NavLink>
                <NavLink to="/admin">Gestionar peliculas</NavLink>
            </div>
        </nav>
    );
}

export default Navbar;