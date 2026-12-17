document.addEventListener('DOMContentLoaded', function () {
    const buscador = document.getElementById('buscarSolicitudEvento');
    const filas = Array.from(document.querySelectorAll('#tablaSolicitudesEventos tr[data-solicitud-evento]'));
    const contador = document.getElementById('conteoSolicitudesEventos');

    if (!buscador || filas.length === 0) {
        return;
    }

    function filtrar() {
        const texto = buscador.value.trim().toLocaleLowerCase();
        let visibles = 0;

        filas.forEach(function (fila) {
            const mostrar = fila.textContent.toLocaleLowerCase().includes(texto);
            fila.hidden = !mostrar;
            if (mostrar) visibles++;
        });

        if (contador) {
            contador.textContent = `Mostrando ${visibles} eventos`;
        }
    }

    buscador.addEventListener('input', filtrar);
});
