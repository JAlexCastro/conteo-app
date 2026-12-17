
document.addEventListener("DOMContentLoaded", () => {

    // =================================
    // BUSCAR BODEGAS
    // =================================

    const buscador = document.getElementById("buscarBodega");
    const warehouseItems = document.querySelectorAll(".warehouse-item");

    if (buscador) {

        buscador.addEventListener("input", () => {

            const filtro = buscador.value
                .toLowerCase()
                .trim();

            warehouseItems.forEach(item => {

                const nombre = item.dataset.nombre || "";

                item.style.display = nombre.includes(filtro)
                    ? ""
                    : "none";

            });

        });
    }

    // =================================
    // INICIALIZAR FORMULARIO
    // =================================

    const formulario = document.getElementById("bodegaForm");

    // Si estamos editando, mantener formulario visible
    if (formulario && formulario.dataset.editando === "true") {
        formulario.classList.add("visible");
    }

    // =================================
    // CERRAR DRAWER AL CAMBIAR DE VISTA
    // =================================

    document.querySelectorAll(".warehouse-select").forEach(link => {
        link.addEventListener("click", () => {
            document.body.classList.remove("drawer-open");
        });
    });

});


// =================================
// FORMULARIO DE BODEGA
// =================================

function abrirFormularioBodega() {

    const formulario = document.getElementById("bodegaForm");

    if (!formulario) return;

    formulario.classList.add("visible");

    formulario.scrollIntoView({
        behavior: "smooth",
        block: "start"
    });

    const nombre = document.getElementById("nombre");

    if (nombre) {
        setTimeout(() => nombre.focus(), 300);
    }
}

function cerrarFormularioBodega() {

    const formulario = document.getElementById("bodegaForm");

    if (formulario) {
        formulario.classList.remove("visible");
    }

}


// =================================
// NIVELES DINÁMICOS
// =================================

function agregarNivel() {

    const container = document.getElementById("levelsContainer");

    if (!container) return;

    const indice = container.querySelectorAll(".level-row").length;

    const numeroNivel = indice + 1;

    const nivel = document.createElement("div");

    nivel.className = "level-row";

    nivel.innerHTML = `
        <div class="level-number">
            <label>Nivel</label>

            <input type="number"
                   name="niveles[${indice}].numero"
                   value="${numeroNivel}"
                   min="1"
                   required>
        </div>

        <div class="level-positions">
            <label>Posiciones</label>

            <input type="number"
                   name="niveles[${indice}].cantidadPosiciones"
                   value="12"
                   min="1"
                   required>
        </div>

        <button type="button"
                class="btn-remove-level"
                onclick="eliminarNivel(this)"
                title="Eliminar nivel">
            ×
        </button>
    `;

    container.appendChild(nivel);

    nivel.querySelector("input").focus();
}


// =================================
// ELIMINAR NIVEL
// =================================

function eliminarNivel(button) {

    const container = document.getElementById("levelsContainer");

    const niveles = container.querySelectorAll(".level-row");

    if (niveles.length <= 1) {
        alert("El rack debe tener al menos un nivel.");
        return;
    }

    button.closest(".level-row").remove();

    actualizarIndicesNiveles();
}


// =================================
// ACTUALIZAR ÍNDICES
// =================================

function actualizarIndicesNiveles() {

    const container = document.getElementById("levelsContainer");

    const niveles = container.querySelectorAll(".level-row");

    niveles.forEach((nivel, index) => {

        const inputs = nivel.querySelectorAll("input");

        inputs[0].name = `niveles[${index}].numero`;

        inputs[1].name = `niveles[${index}].cantidadPosiciones`;

    });

}


// =================================
// CONFIRMAR ELIMINACIÓN
// =================================

function confirmarEliminacion(tipo) {

    if (tipo === "bodega") {

        return confirm(
            "¿Estás seguro de eliminar esta bodega?"
        );

    }

    if (tipo === "rack") {

        return confirm(
            "¿Estás seguro de eliminar este rack?"
        );

    }

    return false;
}
