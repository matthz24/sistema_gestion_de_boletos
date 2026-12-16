document.querySelectorAll('.cat-filtros select').forEach(function (select) {
    select.addEventListener('change', function () {
        select.form.submit();
    });
});

(function () {
    var panel = document.getElementById('panelBoletos');
    if (!panel) {
        return;
    }

    var MAXIMO = 10;
    var subtotal = document.getElementById('subtotal');
    var boton = document.getElementById('btnCarrito');
    var formulario = document.getElementById('formAgregarCarrito');
    var campos = document.getElementById('camposSeleccionCarrito');
    var mensaje = document.getElementById('mensajeCarrito');

    function formato(valor) {
        return '₡' + String(valor).replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
    }

    function cantidadDe(fila) {
        return parseInt(fila.querySelector('[data-cantidad]').textContent, 10) || 0;
    }

    function disponiblesDe(fila) {
        return parseInt(fila.dataset.disponibles, 10) || 0;
    }

    function actualizar() {
        var total = 0;
        panel.querySelectorAll('[data-ticket]').forEach(function (fila) {
            var cantidad = Math.min(MAXIMO, disponiblesDe(fila), cantidadDe(fila));
            fila.querySelector('[data-cantidad]').textContent = cantidad;
            total += cantidad * (parseInt(fila.dataset.precio, 10) || 0);
        });
        subtotal.textContent = formato(total);
        boton.disabled = total === 0;
    }

    panel.addEventListener('click', function (evento) {
        var control = evento.target.closest('[data-accion]');
        if (!control) {
            return;
        }

        var fila = control.closest('[data-ticket]');
        var cantidad = cantidadDe(fila);
        cantidad = control.dataset.accion === 'mas'
                ? Math.min(MAXIMO, disponiblesDe(fila), cantidad + 1)
                : Math.max(0, cantidad - 1);
        fila.querySelector('[data-cantidad]').textContent = cantidad;
        mensaje.hidden = true;
        actualizar();
    });

    formulario.addEventListener('submit', function (evento) {
        campos.replaceChildren();
        var indice = 0;

        panel.querySelectorAll('[data-ticket]').forEach(function (fila) {
            var cantidad = cantidadDe(fila);
            if (cantidad > 0) {
                var id = document.createElement('input');
                id.type = 'hidden';
                id.name = 'items[' + indice + '].tipoEntradaId';
                id.value = fila.dataset.id;
                campos.appendChild(id);

                var unidades = document.createElement('input');
                unidades.type = 'hidden';
                unidades.name = 'items[' + indice + '].cantidad';
                unidades.value = cantidad;
                campos.appendChild(unidades);
                indice++;
            }
        });

        if (indice === 0) {
            evento.preventDefault();
            mensaje.textContent = 'Selecciona al menos un boleto.';
            mensaje.hidden = false;
        }
    });

    actualizar();
})();
