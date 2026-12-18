document.querySelectorAll('[data-modal]').forEach(function (boton) {
    boton.addEventListener('click', function () {
        document.getElementById(boton.dataset.modal).showModal();
    });
});

document.querySelectorAll('[data-cerrar]').forEach(function (boton) {
    boton.addEventListener('click', function () {
        document.getElementById(boton.dataset.cerrar).close();
    });
});

var buscador = document.getElementById('buscarOrganizacion');
if (buscador) {
    buscador.addEventListener('input', function () {
        document.querySelectorAll('#tablaSolicitudes tbody tr').forEach(function (fila) {
            fila.hidden = !fila.textContent.toLowerCase().includes(buscador.value.toLowerCase());
        });
    });
}

const buscadorEventos = document.getElementById('buscarEvento');
const filtroEstadoEventos = document.getElementById('filtroEstado');
const filtroFechaEventos = document.getElementById('filtroFecha');
const filasEventos = document.querySelectorAll('#tablaEventos tr[data-estado]');
const contadorEventos = document.getElementById('contadorEventos');

function filtrarEventos() {
    if (!filasEventos.length) return;

    const texto = (buscadorEventos?.value || '').toLowerCase();
    const estado = filtroEstadoEventos?.value || '';
    const filtroFecha = filtroFechaEventos?.value || '';
    const hoy = new Date();
    hoy.setHours(0, 0, 0, 0);
    const limite = new Date(hoy);
    limite.setDate(limite.getDate() + 30);

    let visibles = 0;

    filasEventos.forEach(fila => {
        const coincideTexto = fila.textContent.toLowerCase().includes(texto);
        const coincideEstado = !estado || fila.dataset.estado === estado;
        const fecha = new Date(fila.dataset.fecha + 'T00:00:00');
        const coincideFecha = !filtroFecha
                || (filtroFecha === 'proximos' && fecha >= hoy && fecha <= limite)
                || (filtroFecha === 'pasados' && fecha < hoy);

        const mostrar = coincideTexto && coincideEstado && coincideFecha;
        fila.hidden = !mostrar;
        if (mostrar) visibles++;
    });

    if (contadorEventos) {
        contadorEventos.textContent = `${visibles} EVENTOS`;
    }
}

[buscadorEventos, filtroEstadoEventos, filtroFechaEventos].forEach(control => {
    control?.addEventListener('input', filtrarEventos);
    control?.addEventListener('change', filtrarEventos);
});


// Confirmación antes de cancelar un evento (HU 16).
document.querySelectorAll('form[data-confirmar]').forEach(function (formulario) {
    formulario.addEventListener('submit', function (evento) {
        if (!window.confirm(formulario.dataset.confirmar)) {
            evento.preventDefault();
        }
    });
});