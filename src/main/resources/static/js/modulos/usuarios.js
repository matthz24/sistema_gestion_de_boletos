// Gestión de usuarios (HU 22): confirmaciones y filtros de la tabla.
document.querySelectorAll('form[data-confirmar]').forEach(function (formulario) {
    formulario.addEventListener('submit', function (evento) {
        if (!window.confirm(formulario.dataset.confirmar)) {
            evento.preventDefault();
        }
    });
});

const buscadorUsuarios = document.getElementById('buscarUsuario');
const filtroRol = document.getElementById('filtroRol');
const filtroEstadoUsuario = document.getElementById('filtroEstadoUsuario');
const contadorUsuarios = document.getElementById('contadorUsuarios');
const filasUsuarios = document.querySelectorAll('[data-usuario-fila]');

function filtrarUsuarios() {
    const texto = (buscadorUsuarios?.value || '').toLowerCase();
    const rol = filtroRol?.value || '';
    const estado = filtroEstadoUsuario?.value || '';
    let visibles = 0;

    filasUsuarios.forEach(function (fila) {
        const mostrar = fila.textContent.toLowerCase().includes(texto)
                && (!rol || fila.dataset.rol === rol)
                && (!estado || fila.dataset.estado === estado);
        fila.hidden = !mostrar;
        if (mostrar) visibles++;
    });
    if (contadorUsuarios) {
        contadorUsuarios.textContent = visibles + ' USUARIOS';
    }
}

[buscadorUsuarios, filtroRol, filtroEstadoUsuario].forEach(function (control) {
    control?.addEventListener('input', filtrarUsuarios);
    control?.addEventListener('change', filtrarUsuarios);
});
