
document.addEventListener("DOMContentLoaded", () => {

    // ==========================================
    // ELEMENTOS DEL FORMULARIO DE PRODUCTOS
    // ==========================================

    const formulario = document.getElementById("formProducto");
    const formularioGuardar = document.getElementById("formGuardarProducto");

    const btnNuevo = document.getElementById("btnNuevoProducto");
    const btnCancelar = document.getElementById("btnCancelarProducto");

    const tituloFormulario = document.getElementById("tituloFormulario");
    const btnGuardar = document.getElementById("btnGuardarProducto");

    // ==========================================
    // ABRIR FORMULARIO PARA REGISTRAR
    // ==========================================

    function abrirFormularioNuevo() {

        if (!formulario || !formularioGuardar) {
            return;
        }

        formularioGuardar.reset();

        // Limpiar el código original: indica que es un registro nuevo.
        const codigoOriginal = formularioGuardar.querySelector(
            '[name="codigoOriginal"]'
        );

        if (codigoOriginal) {
            codigoOriginal.value = "";
        }

        tituloFormulario.textContent = "Registrar producto";
        btnGuardar.textContent = "Guardar producto";

        formulario.hidden = false;

        const codigo = document.getElementById("codigo");

        if (codigo) {
            codigo.focus();
        }

        formulario.scrollIntoView({
            behavior: "smooth",
            block: "start"
        });
    }

    // ==========================================
    // CERRAR FORMULARIO
    // ==========================================

    function cerrarFormulario() {

        if (!formulario) {
            return;
        }

        formulario.hidden = true;
    }

    // ==========================================
    // EVENTOS DEL FORMULARIO
    // ==========================================

    if (btnNuevo) {
        btnNuevo.addEventListener("click", abrirFormularioNuevo);
    }

    if (btnCancelar) {
        btnCancelar.addEventListener("click", cerrarFormulario);
    }

    // ==========================================
    // MODO EDICIÓN
    // ==========================================

    // Si el servidor cargó un producto para editar,
    // el formulario debe mostrarse automáticamente.
    if (formulario && formulario.dataset.editing === "true") {

        formulario.hidden = false;

        tituloFormulario.textContent = "Editar producto";
        btnGuardar.textContent = "Guardar cambios";

        formulario.scrollIntoView({
            behavior: "smooth",
            block: "start"
        });
    }

    // ==========================================
    // IMPORTACIÓN EXCEL
    // ==========================================

    const btnImportar = document.getElementById("btnImportarExcel");
    const inputExcel = document.getElementById("archivoExcel");
    const formImportar = document.getElementById("formImportarExcel");

    if (btnImportar && inputExcel && formImportar) {

        btnImportar.addEventListener("click", () => {
            inputExcel.click();
        });

        inputExcel.addEventListener("change", () => {

            if (!inputExcel.files || inputExcel.files.length === 0) {
                return;
            }

            const archivo = inputExcel.files[0];
            const nombre = archivo.name.toLowerCase();

            if (!nombre.endsWith(".xlsx")) {
                alert("Selecciona un archivo Excel con extensión .xlsx.");
                inputExcel.value = "";
                return;
            }

            const confirmar = confirm(
                "La importación reemplazará todo el stock actual.\n\n" +
                "¿Deseas continuar con el archivo seleccionado?"
            );

            if (confirmar) {
                formImportar.submit();
            } else {
                inputExcel.value = "";
            }

        });
    }

});

// ==========================================
// CONFIRMACIÓN DE ELIMINACIÓN
// ==========================================

function confirmarEliminacion() {

    return confirm(
        "¿Estás seguro de que deseas eliminar este producto?"
    );
}
