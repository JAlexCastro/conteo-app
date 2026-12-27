
document.addEventListener("DOMContentLoaded", function () {

    // =========================================
    // BÚSQUEDA DE BODEGAS
    // =========================================

    const buscarBodega = document.getElementById("buscarBodega");
    const warehouseItems = document.querySelectorAll(".warehouse-item");

    if (buscarBodega) {
        buscarBodega.addEventListener("input", function () {

            const busqueda = this.value
                .toLowerCase()
                .trim();

            warehouseItems.forEach(function (item) {

                const nombre = item.dataset.nombre || "";

                item.style.display = nombre.includes(busqueda)
                    ? ""
                    : "none";

            });

        });
    }

    // =========================================
    // ESTADO INICIAL DEL FORMULARIO DE BODEGA
    // =========================================

    const bodegaForm = document.getElementById("bodegaForm");

    if (bodegaForm) {

        const editando = bodegaForm.dataset.editando === "true";

        if (editando) {
            bodegaForm.classList.add("active");
        } else {
            bodegaForm.classList.remove("active");
        }

    }

    // =========================================
    // CERRAR DRAWER AL SELECCIONAR BODEGA
    // =========================================

    const warehouseSelects = document.querySelectorAll(".warehouse-select");

    warehouseSelects.forEach(function (link) {

        link.addEventListener("click", function () {

            document.body.classList.remove("drawer-open");

        });

    });

});


// =========================================
// FORMULARIO DE BODEGA
// =========================================

function abrirFormularioBodega() {

    const formulario = document.getElementById("bodegaForm");

    if (!formulario) {
        console.error("No se encontró el formulario #bodegaForm");
        return;
    }

    formulario.classList.add("active");
    formulario.style.display = "block";

    formulario.scrollIntoView({
        behavior: "smooth",
        block: "start"
    });
}

function cerrarFormularioBodega() {

    const formulario = document.getElementById("bodegaForm");

    if (!formulario) return;

    formulario.classList.remove("active");
    formulario.style.display = "none";
}


function cerrarFormularioBodega() {

    const formulario = document.getElementById("bodegaForm");

    if (!formulario) return;

    formulario.classList.remove("active");

}


// =========================================
// AGREGAR ROW AL RACK
// =========================================

function agregarNivel() {

    const container = document.getElementById("levelsContainer");

    if (!container) return;

    const index = container.querySelectorAll(".level-row").length;

    const row = document.createElement("div");

    row.className = "level-row";

    row.innerHTML = `
        <div class="level-number">

            <label>ROW</label>

            <input
                type="text"
                name="niveles[${index}].numero"
                placeholder="Ej: R4"
                maxlength="30"
                required
            >

        </div>

        <div class="level-positions">

            <label>Identificador de posición</label>

            <input
                type="text"
                name="niveles[${index}].cantidadPosiciones"
                placeholder="Ej: 016"
                maxlength="30"
                required
            >

        </div>

        <button
            type="button"
            class="btn-remove-level"
            onclick="eliminarNivel(this)"
            title="Eliminar ROW"
        >
            ×
        </button>
    `;

    container.appendChild(row);

    actualizarIndicesNiveles();

}


// =========================================
// ELIMINAR ROW
// =========================================

function eliminarNivel(button) {

    const row = button.closest(".level-row");

    if (!row) return;

    row.remove();

    actualizarIndicesNiveles();

}


// =========================================
// ACTUALIZAR ÍNDICES DE ROW
// =========================================

function actualizarIndicesNiveles() {

    const container = document.getElementById("levelsContainer");

    if (!container) return;

    const rows = container.querySelectorAll(".level-row");

    rows.forEach(function (row, index) {

        const inputs = row.querySelectorAll("input");

        if (inputs.length >= 2) {

            inputs[0].name = `niveles[${index}].numero`;

            inputs[1].name = `niveles[${index}].cantidadPosiciones`;

        }

    });

}


// =========================================
// CONFIRMAR ELIMINACIONES
// =========================================

function confirmarEliminacion(tipo) {

    let mensaje;

    if (tipo === "bodega") {

        mensaje = "¿Estás seguro de eliminar esta bodega?";

    } else if (tipo === "rack") {

        mensaje = "¿Estás seguro de eliminar este rack?";

    } else {

        mensaje = "¿Estás seguro de realizar esta eliminación?";

    }

    return window.confirm(mensaje);

}
