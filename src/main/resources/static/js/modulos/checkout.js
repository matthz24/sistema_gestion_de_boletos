(function () {
    var paymentOptions = document.querySelectorAll('[data-payment-option]');
    var cardFields = document.getElementById('camposTarjeta');
    var payButton = document.getElementById('btnPagar');
    var terms = document.getElementById('aceptaCondiciones');
    var notice = document.getElementById('avisoPago');

    // La vista también carga el módulo cuando el carrito está vacío.
    if (!cardFields || !payButton || !terms || !notice) {
        return;
    }

    function updatePaymentSelection() {
        var selectedMethod = document.querySelector('input[name="metodoPagoVista"]:checked');

        paymentOptions.forEach(function (option) {
            var radio = option.querySelector('input[type="radio"]');
            var image = option.querySelector('[data-radio-image]');
            var selected = radio.checked;

            option.classList.toggle('is-selected', selected);
            image.src = selected ? image.dataset.radioOn : image.dataset.radioOff;
        });

        cardFields.hidden = !selectedMethod || selectedMethod.value !== 'tarjeta';
    }

    paymentOptions.forEach(function (option) {
        option.querySelector('input[type="radio"]').addEventListener('change', updatePaymentSelection);
    });

    payButton.addEventListener('click', function () {
        notice.hidden = false;
        notice.textContent = terms.checked
                ? 'El procesamiento de pagos aún no está disponible. No se realizó ningún cobro.'
                : 'Acepta las condiciones de compra para continuar.';
    });

    updatePaymentSelection();
})();
