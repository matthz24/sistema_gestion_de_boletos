document.addEventListener('DOMContentLoaded', function () {
    const buscador = document.getElementById('buscarEstadoEvento');
    const filas = Array.from(
        document.querySelectorAll('#tablaEstadoEventos tr[data-evento-estado]')
    );
    const conteo = document.getElementById('conteoEstadoEventos');

    if (!buscador) return;

    function filtrarEventos() {
        const texto = buscador.value.trim().toLocaleLowerCase();
        let visibles = 0;

        filas.forEach(function (fila) {
            const coincide = fila.textContent.toLocaleLowerCase().includes(texto);
            fila.hidden = !coincide;
            if (coincide) visibles++;
        });

        if (conteo) {
            conteo.textContent = `Mostrando ${visibles} de ${filas.length} eventos`;
        }
    }

    buscador.addEventListener('input', filtrarEventos);
});
