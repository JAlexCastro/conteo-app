document.addEventListener("DOMContentLoaded", () => {
    const panel = document.getElementById("comparisonFilters");
    if (!panel) return;

    const rows = [...document.querySelectorAll(".comparison-row")];
    const controls = [...panel.querySelectorAll("input, select")];
    const visibleCount = document.getElementById("visibleCount");
    const empty = document.getElementById("filterEmpty");
    const numberFormat = new Intl.NumberFormat("es-CL", { minimumFractionDigits: 2, maximumFractionDigits: 3 });

    const countControls = controls.filter(control => control.dataset.countMatch);
    const table = document.querySelector(".compare-table");
    const filteredCountCard = document.getElementById("filteredCountCard");
    const exportFiltered = document.getElementById("exportFiltered");

    // Las mismas reglas están en FiltroComparacion.java, que genera el Excel filtrado.
    function matches(row, control) {
        const value = control.value.trim();
        if (!value) return true;
        const { contains, match, min, max } = control.dataset;
        if (contains) return (row.dataset[contains] || "").toLowerCase().includes(value.toLowerCase());
        if (match) return row.dataset[match] === value;
        if (min) return Number(row.dataset[min]) >= Number(value);
        return Number(row.dataset[max]) <= Number(value);
    }

    // Muestra solo los conteos del usuario y la bodega elegidos, y devuelve su suma.
    function filterCounts(row, activeCounts) {
        let found = 0;
        let total = 0;
        row.querySelectorAll(".count-item").forEach(item => {
            const show = activeCounts.every(control => item.dataset[control.dataset.countMatch] === control.value);
            item.hidden = !show;
            if (show) {
                found++;
                total += Number(item.dataset.quantity);
            }
        });
        row.querySelector("td.filtered-count").textContent = numberFormat.format(total);
        const details = row.querySelector(".count-details");
        if (details) details.open = activeCounts.length > 0;
        return { found, total };
    }

    function applyFilters() {
        const active = controls.filter(control => control.value.trim());
        const activeCounts = countControls.filter(control => control.value);
        const activeRows = active.filter(control => !control.dataset.countMatch);
        let filteredTotal = 0;
        let visible = 0;
        let stockTotal = 0;
        let countedTotal = 0;
        rows.forEach(row => {
            const counts = filterCounts(row, activeCounts);
            const show = activeRows.every(control => matches(row, control)) &&
                (activeCounts.length === 0 || counts.found > 0);
            row.hidden = !show;
            if (show) {
                visible++;
                filteredTotal += counts.total;
                stockTotal += Number(row.dataset.stock || 0);
                countedTotal += Number(row.dataset.counted || 0);
            }
        });
        table.classList.toggle("with-count-filter", activeCounts.length > 0);
        filteredCountCard.hidden = activeCounts.length === 0;
        document.getElementById("filteredCountValue").textContent = numberFormat.format(filteredTotal);
        exportFiltered.disabled = active.length === 0 || visible === 0;
        visibleCount.textContent = visible;
        empty.hidden = visible !== 0 || rows.length === 0;
        document.getElementById("totalStockValue").textContent = numberFormat.format(stockTotal);
        document.getElementById("totalCountedValue").textContent = numberFormat.format(countedTotal);
        document.getElementById("totalDifferenceValue").textContent = numberFormat.format(countedTotal - stockTotal);
    }

    exportFiltered.addEventListener("click", () => {
        const params = new URLSearchParams({ inventarioId: exportFiltered.dataset.inventarioId });
        controls.forEach(control => {
            const value = control.value.trim();
            if (value) params.set(control.name, value);
        });
        window.location.href = `${exportFiltered.dataset.url}?${params}`;
    });

    controls.forEach(control => control.addEventListener("input", applyFilters));
    document.getElementById("clearComparisonFilters").addEventListener("click", () => {
        controls.forEach(control => { control.value = ""; });
        applyFilters();
    });
    applyFilters();
});
