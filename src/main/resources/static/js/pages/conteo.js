document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("conteoForm");
    const rows = document.getElementById("productosEncontrados");
    const bodega = document.getElementById("bodegaId");
    const rack = document.getElementById("rackId");
    const nivel = document.getElementById("nivel");
    const posicion = document.getElementById("posicion");
    const fila = document.getElementById("fila");
    const rackGroup = document.getElementById("rackGroup");
    const nivelGroup = document.getElementById("nivelGroup");
    const posicionGroup = document.getElementById("posicionGroup");
    const locationMessage = document.getElementById("locationMessage");
    const rackConfigurationMessage = document.getElementById("rackConfigurationMessage");
    const warehouses = [...document.querySelectorAll("#warehouseData .warehouse-data")];
    const products = [...document.querySelectorAll("#stockData .stock-product")].map(item => ({
        id: item.dataset.id,
        code: item.dataset.code || "",
        name: item.dataset.name || "",
        lot: item.dataset.lote || ""
    }));

    const warehouseData = () => warehouses.find(item => item.dataset.id === bodega.value);
    const rackData = () => warehouseData()?.querySelector(`.rack-data[data-id="${rack.value}"]`);
    const reset = (select, label) => {
        select.replaceChildren(new Option(label, ""));
        select.value = "";
    };
    const add = (select, value, label) => select.add(new Option(label, value));

    function updateWarehouse() {
        const data = warehouseData();
        reset(rack, "Seleccionar rack");
        reset(nivel, "Seleccionar ROW");
        reset(posicion, "Seleccionar posición");
        fila.value = "";
        locationMessage.hidden = true;
        rackConfigurationMessage.hidden = true;
        if (!data) {
            rackGroup.hidden = nivelGroup.hidden = posicionGroup.hidden = true;
            return;
        }
        const usesRacks = data.dataset.racks === "true";
        rackGroup.hidden = !usesRacks;
        nivelGroup.hidden = !usesRacks;
        posicionGroup.hidden = false;
        if (usesRacks) {
            const configuredRacks = [...data.querySelectorAll(".rack-data")];
            configuredRacks.forEach(item => add(rack, item.dataset.id, item.dataset.code || item.dataset.id));
            rackConfigurationMessage.hidden = configuredRacks.length > 0;
        } else if (!data.querySelector(".warehouse-position-data")) {
            posicionGroup.hidden = true;
            locationMessage.hidden = false;
        } else {
            nivelGroup.hidden = false;
            const rowsInWarehouse = [...new Set([...data.querySelectorAll(".warehouse-position-data")].map(item => item.dataset.row))];
            rowsInWarehouse.forEach(value => add(nivel, value, value));
        }
    }

    function updateRack() {
        reset(nivel, "Seleccionar ROW");
        reset(posicion, "Seleccionar posición");
        fila.value = "";
        const data = rackData();
        if (!data) return;
        const rows = [...new Set([...data.querySelectorAll(".rack-position-data")]
            .map(item => item.dataset.row)
            .filter(Boolean))];
        rows.forEach(value => add(nivel, value, value));
    }

    function updateLevel() {
        reset(posicion, "Seleccionar posición");
        fila.value = nivel.value;
        if (!nivel.value) return;
        const data = warehouseData();
        if (data?.dataset.racks === "true") {
            const positions = [...new Set([...(rackData()?.querySelectorAll(".rack-position-data") || [])]
                .filter(item => item.dataset.row === nivel.value)
                .map(item => item.dataset.position)
                .filter(Boolean))];
            positions.forEach(value => add(posicion, value, value));
        } else {
            const positions = [...new Set([...(data?.querySelectorAll(".warehouse-position-data") || [])]
                .filter(item => item.dataset.row === nivel.value)
                .map(item => item.dataset.position)
                .filter(Boolean))];
            positions.forEach(value => add(posicion, value, value));
        }
    }

    function reindex() {
        [...rows.querySelectorAll(".producto-conteo-row")].forEach((row, index) => {
            row.querySelector(".stock-item-id").name = `detalles[${index}].stockItemId`;
            row.querySelector('[name$=".lote"]').name = `detalles[${index}].lote`;
            row.querySelector('[name$=".cantidadFisica"]').name = `detalles[${index}].cantidadFisica`;
            row.querySelector('[name$=".fechaVencimiento"]').name = `detalles[${index}].fechaVencimiento`;
            row.querySelector('[name$=".observaciones"]').name = `detalles[${index}].observaciones`;
        });
    }

    function configureSearch(row) {
        const input = row.querySelector(".producto-buscador");
        const id = row.querySelector(".stock-item-id");
        const suggestions = row.querySelector(".producto-sugerencias");
        input.addEventListener("input", () => {
            id.value = "";
            suggestions.replaceChildren();
            const query = input.value.trim().toLocaleLowerCase();
            if (!query) { suggestions.hidden = true; return; }
            const matches = products.filter(product => `${product.code} ${product.name}`.toLocaleLowerCase().includes(query)).slice(0, 10);
            matches.forEach(product => {
                const option = document.createElement("button");
                option.type = "button";
                option.className = "producto-sugerencia";
                option.textContent = `${product.code} - ${product.name}`;
                option.addEventListener("click", () => {
                    input.value = option.textContent;
                    id.value = product.id;
                    row.querySelector('[name$=".lote"]').value = product.lot;
                    suggestions.hidden = true;
                });
                suggestions.append(option);
            });
            if (!matches.length) {
                const empty = document.createElement("div");
                empty.className = "sin-resultados";
                empty.textContent = "No se encontraron productos.";
                suggestions.append(empty);
            }
            suggestions.hidden = false;
        });
        input.addEventListener("blur", () => setTimeout(() => { suggestions.hidden = true; }, 150));
    }

    window.agregarProductoConteo = () => {
        const row = rows.querySelector(".producto-conteo-row").cloneNode(true);
        row.querySelectorAll("input").forEach(input => { input.value = ""; });
        row.querySelector(".producto-sugerencias").replaceChildren();
        row.querySelector(".producto-sugerencias").hidden = true;
        rows.append(row);
        configureSearch(row);
        reindex();
        row.querySelector(".producto-buscador").focus();
    };

    window.eliminarProductoConteo = button => {
        if (rows.querySelectorAll(".producto-conteo-row").length <= 1) return;
        button.closest(".producto-conteo-row").remove();
        reindex();
    };

    bodega.addEventListener("change", updateWarehouse);
    rack.addEventListener("change", updateRack);
    nivel.addEventListener("change", updateLevel);
    document.querySelectorAll(".producto-conteo-row").forEach(configureSearch);
    document.querySelector(".add-product-button").addEventListener("click", window.agregarProductoConteo);
    form.addEventListener("submit", event => {
        reindex();
        if ([...rows.querySelectorAll(".stock-item-id")].some(input => !input.value)) {
            event.preventDefault();
            alert("Selecciona un producto de la lista de sugerencias en cada fila.");
        }
    });
    updateWarehouse();

    if (form.dataset.pendingBodega) {
        bodega.value = form.dataset.pendingBodega;
        updateWarehouse();

        if (form.dataset.pendingRack) {
            rack.value = form.dataset.pendingRack;
            updateRack();
        }

        if (form.dataset.pendingLevel) {
            nivel.value = form.dataset.pendingLevel;
            updateLevel();
        }

        if (form.dataset.pendingPosition) {
            posicion.value = form.dataset.pendingPosition;
        }

        fila.value = form.dataset.pendingRow || form.dataset.pendingLevel || "";
    }

    if (form.dataset.confirmUpdate === "true") {
        const confirmar = window.confirm(
            "La posición ya está contabilizada. ¿Deseas actualizar el conteo existente con los datos ingresados?"
        );
        if (confirmar) {
            document.getElementById("actualizarExistente").value = "true";
            form.requestSubmit();
        }
    }
});
