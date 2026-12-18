// "Descargar boletos": abre el diálogo de impresión (con "Guardar como PDF").
// La hoja de estilos de impresión deja solo el detalle de la compra y los QR.
const botonDescarga = document.getElementById('btnDescargarBoletos');
if (botonDescarga) {
    botonDescarga.addEventListener('click', function () {
        window.print();
    });
}
