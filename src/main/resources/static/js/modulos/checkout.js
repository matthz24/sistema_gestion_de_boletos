(function () {
    var paymentOptions = document.querySelectorAll('[data-payment-option]');
    var cardFields = document.getElementById('camposTarjeta');
    var payButton = document.getElementById('btnPagar');
    var paymentForm = document.getElementById('formPago');

    // La vista también carga el módulo cuando el carrito está vacío.
    if (!cardFields || !payButton || !paymentForm) {
        return;
    }

    function updatePaymentSelection() {
        var selectedMethod = document.querySelector('input[name="metodoPagoVista"]:checked');

        paymentOptions.forEach(function (option) {
            var radio = option.querySelector('input[type="radio"]');
            var image = option.querySelector('[data-radio-image]');
            var selected = radio.checked && !radio.disabled;

            option.classList.toggle('is-selected', selected);
            if (image) {
                image.src = selected ? image.dataset.radioOn : image.dataset.radioOff;
            }
        });

        cardFields.hidden = !selectedMethod || selectedMethod.value !== 'tarjeta';
    }

    paymentOptions.forEach(function (option) {
        option.querySelector('input[type="radio"]').addEventListener('change', updatePaymentSelection);
    });

    paymentForm.addEventListener('submit', function () {
        payButton.disabled = true;
        payButton.textContent = 'Procesando pago simulado…';
    });

    updatePaymentSelection();
})();
