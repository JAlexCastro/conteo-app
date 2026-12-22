
document.addEventListener("DOMContentLoaded", () => {

    const bodegaSelect = document.getElementById("bodegaId");
    const rackSelect = document.getElementById("rackId");
    const nivelSelect = document.getElementById("nivel");
    const posicionSelect = document.getElementById("posicion");
    const filaHidden = document.getElementById("fila");

    const grupoRack = document.getElementById("grupoRack");
    const grupoNivel = document.getElementById("grupoNivel");
    const grupoPosicion = document.getElementById("grupoPosicion");

    const avisoUbicacion = document.getElementById("ubicacionSimple");
    const tablaProductos = document.getElementById("productosConteo");
    const btnAgregar = document.getElementById("btnAgregarProducto");
    const formConteo = document.getElementById("formConteo");

    // Ubicaciones registradas en BodegaService.
    const ubicaciones = [
        ...document.querySelectorAll("#ubicacionesRegistradas option")
    ];

    // Opciones originales de racks y ROW.
    const racksOriginales = [
        ...rackSelect.querySelectorAll("option")
    ].filter(option => option.value);

    const nivelesOriginales = [
        ...nivelSelect.querySelectorAll("option")
    ].filter(option => option.value);


    // ==========================================
    // UTILIDADES
    // ==========================================

    function resetSelect(select, texto) {

        select.innerHTML = "";

        const option = document.createElement("option");
        option.value = "";
        option.textContent = texto;

        select.appendChild(option);
    }


    function opcionesUbicacion(bodegaId, rackId) {

        return ubicaciones.filter(ubicacion =>
            ubicacion.dataset.bodega === bodegaId &&
            (ubicacion.dataset.rack || "") === (rackId || "")
        );
    }


    // ==========================================
    // CARGAR POSICIONES
    // ==========================================

    function cargarPosiciones(bodegaId, rackId, fila) {

        resetSelect(posicionSelect, "Seleccionar posición");

        const posiciones = opcionesUbicacion(bodegaId, rackId)
            .filter(ubicacion =>
                fila === null || ubicacion.dataset.fila === fila
            );

        posiciones.forEach(ubicacion => {

            const option = document.createElement("option");

            option.value = ubicacion.value;

            // Para bodegas sin racks mostramos también la fila.
            option.textContent = rackId
                ? ubicacion.value
                : `${ubicacion.dataset.fila} - ${ubicacion.value}`;

            option.dataset.fila = ubicacion.dataset.fila;

            posicionSelect.appendChild(option);
        });

        posicionSelect.disabled = posiciones.length === 0;
        posicionSelect.required = posiciones.length > 0;

        if (posiciones.length === 0) {
            posicionSelect.required = false;
        }
    }


    // ==========================================
    // ACTUALIZAR BODEGA
    // ==========================================

    function actualizarBodega() {

        const opcion = bodegaSelect.selectedOptions[0];

        const utilizaRacks =
            opcion?.dataset.utilizaRacks === "true";

        resetSelect(rackSelect, "Seleccionar rack");
        resetSelect(nivelSelect, "Seleccionar ROW");
        resetSelect(posicionSelect, "Seleccionar posición");

        rackSelect.disabled = true;
        nivelSelect.disabled = true;
        posicionSelect.disabled = true;

        rackSelect.required = false;
        nivelSelect.required = false;
        posicionSelect.required = false;

        filaHidden.value = "";

        grupoRack.hidden = !utilizaRacks;
        grupoNivel.hidden = !utilizaRacks;
        grupoPosicion.hidden = false;

        avisoUbicacion.hidden = true;

        if (!opcion) {
            return;
        }

        const bodegaId = bodegaSelect.value;

        // BODEGA CON RACKS
        if (utilizaRacks) {

            racksOriginales.forEach(rack => {

                if (rack.dataset.bodega === bodegaId) {
                    rackSelect.appendChild(rack.cloneNode(true));
                }

            });

            rackSelect.disabled = rackSelect.options.length <= 1;
            rackSelect.required = rackSelect.options.length > 1;

            return;
        }

        // BODEGA SIN RACKS
        const posiciones = opcionesUbicacion(bodegaId, "");

        if (posiciones.length > 0) {

            cargarPosiciones(bodegaId, "", null);

            avisoUbicacion.hidden = true;

        } else {

            grupoPosicion.hidden = true;

            avisoUbicacion.hidden = false;
        }
    }


    // ==========================================
    // ACTUALIZAR RACK
    // ==========================================

    function actualizarRack() {

        resetSelect(nivelSelect, "Seleccionar ROW");
        resetSelect(posicionSelect, "Seleccionar posición");

        nivelSelect.disabled = true;
        nivelSelect.required = false;

        posicionSelect.disabled = true;
        posicionSelect.required = false;

        filaHidden.value = "";

        if (!rackSelect.value) {
            return;
        }

        nivelesOriginales.forEach(nivel => {

            if (nivel.dataset.rack === rackSelect.value) {
                nivelSelect.appendChild(nivel.cloneNode(true));
            }

        });

        nivelSelect.disabled = nivelSelect.options.length <= 1;
        nivelSelect.required = nivelSelect.options.length > 1;
    }


    // ==========================================
    // ACTUALIZAR ROW
    // ==========================================

    function actualizarNivel() {

        const fila = nivelSelect.value;

        filaHidden.value = fila;

        resetSelect(posicionSelect, "Seleccionar posición");

        posicionSelect.disabled = true;
        posicionSelect.required = false;

        if (!fila) {
            return;
        }

        cargarPosiciones(
            bodegaSelect.value,
            rackSelect.value,
            fila
        );
    }


    // ==========================================
    // ACTUALIZAR POSICIÓN
    // ==========================================

    function actualizarPosicion() {

        const opcion = posicionSelect.selectedOptions[0];

        if (!opcion || !opcion.value) {
            return;
        }

        // En bodegas sin racks, la fila se obtiene
        // automáticamente de la ubicación seleccionada.
        if (!rackSelect.value || grupoRack.hidden) {
            filaHidden.value = opcion.dataset.fila || "";
        }
    }


    // ==========================================
    // PRODUCTOS
    // ==========================================

    function obtenerOpcionesProductos() {

        const selectOriginal =
            document.querySelector(".product-select");

        return selectOriginal.innerHTML;
    }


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
                       step="0.01"
                       placeholder="0,00"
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


    // ==========================================
    // ACTUALIZAR ÍNDICES DEL FORMULARIO
    // ==========================================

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


    // ==========================================
    // ELIMINAR PRODUCTO
    // ==========================================

    window.eliminarFila = function (boton) {

        const filas = tablaProductos.querySelectorAll(".product-row");

        if (filas.length <= 1) {
            alert("Debes mantener al menos un producto.");
            return;
        }

        boton.closest("tr").remove();

        actualizarIndices();
    };


    // ==========================================
    // EVENTOS
    // ==========================================

    bodegaSelect.addEventListener("change", actualizarBodega);

    rackSelect.addEventListener("change", actualizarRack);

    nivelSelect.addEventListener("change", actualizarNivel);

    posicionSelect.addEventListener("change", actualizarPosicion);

    btnAgregar.addEventListener("click", agregarProducto);

    formConteo.addEventListener("submit", () => {

        actualizarIndices();
        actualizarPosicion();

    });


    // ==========================================
    // ESTADO INICIAL
    // ==========================================

    actualizarBodega();

    actualizarIndices();

});

const stockProducts = [
    ...document.querySelectorAll("#stockProducts .stock-product")
].map(element => ({
    id: element.dataset.id,
    code: element.dataset.code || "",
    name: element.dataset.name || "",
    lote: element.dataset.lote || ""
}));

function initializeProductSearch(row) {

    const input = row.querySelector(".product-search-input");
    const hiddenId = row.querySelector(".product-id");
    const results = row.querySelector(".product-results");
    const selected = row.querySelector(".selected-product");

    input.addEventListener("input", () => {

        const query = input.value.trim().toLowerCase();

        hiddenId.value = "";
        selected.textContent = "";
        results.innerHTML = "";

        if (query.length < 2) {
            results.hidden = true;
            return;
        }

        const matches = stockProducts
            .filter(product =>
                product.code.toLowerCase().includes(query) ||
                product.name.toLowerCase().includes(query)
            )
            .slice(0, 15);

        matches.forEach(product => {

            const option = document.createElement("div");

            option.className = "product-result";

            // Mostrar exclusivamente código y nombre.
            option.textContent = `${product.code} - ${product.name}`;

            option.addEventListener("click", () => {

                hiddenId.value = product.id;

                input.value = `${product.code} - ${product.name}`;

                selected.textContent = "Producto seleccionado";

                results.hidden = true;

                const loteInput = row.querySelector(".lote-input");

                if (loteInput) {
                    loteInput.value = product.lote;
                }

            });

            results.appendChild(option);

        });

        if (matches.length === 0) {

            const empty = document.createElement("div");

            empty.className = "product-result";
            empty.textContent = "No se encontraron productos.";

            results.appendChild(empty);

        }

        results.hidden = false;

    });

    document.addEventListener("click", event => {

        if (!row.contains(event.target)) {
            results.hidden = true;
        }

    });

}