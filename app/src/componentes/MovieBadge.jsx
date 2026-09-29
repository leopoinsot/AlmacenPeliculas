export default function MovieBadge({ texto, clase, variante = "formato" }) {
    const claseFinal = clase ? clase : `movie-badge badge-${variante}`;

    return (
        <span className={claseFinal}>
            {texto}
        </span>
    );
}