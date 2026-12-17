
document.addEventListener("DOMContentLoaded", () => {

    const bodegaSelect = document.getElementById("bodegaId");
    const rackSelect = document.getElementById("rackId");
    const nivelSelect = document.getElementById("nivel");
    const posicionSelect = document.getElementById("posicion");

    const avisoUbicacion = document.getElementById("ubicacionSimple");
    const tablaProductos = document.getElementById("productosConteo");
    const btnAgregar = document.getElementById("btnAgregarProducto");
    const formConteo = document.getElementById("formConteo");

    // Conserva las opciones originales generadas por Thymeleaf.
    const racksOriginales = [...rackSelect.querySelectorAll("option")]
        .filter(option => option.value !== "")
        .map(option => option.cloneNode(true));

    const nivelesOriginales = [...nivelSelect.querySelectorAll("option")]
        .filter(option => option.value !== "")
        .map(option => option.cloneNode(true));

    // Reinicia un selector sin perder las opciones originales.
    function resetSelect(select, texto) {

        select.innerHTML = "";

        const option = document.createElement("option");
        option.value = "";
        option.textContent = texto;

        select.appendChild(option);
    }

    // Actualiza los racks disponibles según la bodega seleccionada.
    function actualizarBodega() {

        const opcion = bodegaSelect.selectedOptions[0];

        const utilizaRacks =
            opcion?.dataset.utilizaRacks === "true";

        resetSelect(rackSelect, "Seleccionar rack");
        resetSelect(nivelSelect, "Seleccionar nivel");
        resetSelect(posicionSelect, "Seleccionar posición");

        rackSelect.disabled = true;
        nivelSelect.disabled = true;
        posicionSelect.disabled = true;

        rackSelect.required = utilizaRacks;
        nivelSelect.required = utilizaRacks;
        posicionSelect.required = utilizaRacks;

        avisoUbicacion.hidden = !opcion || utilizaRacks;

        if (!opcion || !utilizaRacks) {
            return;
        }

        // Recupera únicamente los racks de la bodega seleccionada.
        racksOriginales.forEach(rack => {

            if (rack.dataset.bodega === bodegaSelect.value) {
                rackSelect.appendChild(rack.cloneNode(true));
            }

        });

        rackSelect.disabled = false;
    }

    // Actualiza los niveles correspondientes al rack seleccionado.
    function actualizarRack() {

        resetSelect(nivelSelect, "Seleccionar nivel");
        resetSelect(posicionSelect, "Seleccionar posición");

        nivelSelect.disabled = true;
        posicionSelect.disabled = true;

        if (!rackSelect.value) {
            return;
        }

        nivelesOriginales.forEach(nivel => {

            if (nivel.dataset.rack === rackSelect.value) {
                nivelSelect.appendChild(nivel.cloneNode(true));
            }

        });

        nivelSelect.disabled = false;
    }

    // Genera las posiciones disponibles según el nivel seleccionado.
    function actualizarNivel() {

        resetSelect(posicionSelect, "Seleccionar posición");

        const opcion = nivelSelect.selectedOptions[0];

        if (!opcion || !opcion.value) {
            posicionSelect.disabled = true;
            return;
        }

        const cantidad = Number(opcion.dataset.posiciones);

        for (let i = 1; i <= cantidad; i++) {

            const option = document.createElement("option");

            option.value = i;
            option.textContent = `Posición ${i}`;

            posicionSelect.appendChild(option);
        }

        posicionSelect.disabled = false;
    }

    // Obtiene las opciones de productos disponibles.
    function obtenerOpcionesProductos() {

        const selectOriginal = document.querySelector(".product-select");

        return selectOriginal.innerHTML;
    }

    // Agrega una fila para registrar otro producto o lote.
    function agregarProducto() {

        const fila = document.createElement("tr");
        fila.className = "product-row";

        fila.innerHTML = `
            <td>
                <select class="product-select" required>
                    ${obtenerOpcionesProductos()}
                </select>
            </td>

            <td>
                <input type="text"
                       placeholder="Código de lote"
                       required>
            </td>

            <td>
                <input type="number"
                       min="0"
                       step="any"
                       placeholder="0"
                       required>
            </td>

            <td>
                <input type="date">
            </td>

            <td>
                <textarea rows="1"
                          placeholder="Ej: Sacos dañados"></textarea>
            </td>

            <td>
                <button type="button"
                        class="btn-remove"
                        onclick="eliminarFila(this)"
                        title="Eliminar producto">
                    ×
                </button>
            </td>
        `;

        tablaProductos.appendChild(fila);

        actualizarIndices();
    }

    // Actualiza los índices para que Spring reciba correctamente la lista.
    function actualizarIndices() {

        const filas = tablaProductos.querySelectorAll(".product-row");

        filas.forEach((fila, index) => {

            fila.querySelector(".product-select").name =
                `detalles[${index}].codigoProducto`;

            fila.querySelector('input[type="text"]').name =
                `detalles[${index}].lote`;

            fila.querySelector('input[type="number"]').name =
                `detalles[${index}].cantidadFisica`;

            fila.querySelector('input[type="date"]').name =
                `detalles[${index}].fechaVencimiento`;

            fila.querySelector("textarea").name =
                `detalles[${index}].observaciones`;
        });
    }

    // Elimina una fila sin dejar índices discontinuos.
    window.eliminarFila = function (boton) {

        const filas = tablaProductos.querySelectorAll(".product-row");

        if (filas.length <= 1) {
            alert("Debes mantener al menos un producto.");
            return;
        }

        boton.closest("tr").remove();

        actualizarIndices();
    };

    // Eventos de los selectores de ubicación.
    bodegaSelect.addEventListener("change", actualizarBodega);
    rackSelect.addEventListener("change", actualizarRack);
    nivelSelect.addEventListener("change", actualizarNivel);

    // Evento para agregar productos.
    btnAgregar.addEventListener("click", agregarProducto);

    // Reorganiza los índices antes de enviar el formulario.
    formConteo.addEventListener("submit", actualizarIndices);

    // Estado inicial.
    actualizarBodega();
    actualizarIndices();

});
