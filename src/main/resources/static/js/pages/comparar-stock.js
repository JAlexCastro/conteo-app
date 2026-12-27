document.addEventListener("DOMContentLoaded", () => {
    const panel = document.getElementById("comparisonFilters");
    if (!panel) return;

    const rows = [...document.querySelectorAll(".comparison-row")];
    const controls = [...panel.querySelectorAll("input, select")];
    const visibleCount = document.getElementById("visibleCount");
    const empty = document.getElementById("filterEmpty");
    const numberFormat = new Intl.NumberFormat("es-CL", { minimumFractionDigits: 2, maximumFractionDigits: 3 });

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

    function applyFilters() {
        const active = controls.filter(control => control.value.trim());
        let visible = 0;
        let stockTotal = 0;
        let countedTotal = 0;
        rows.forEach(row => {
            const show = active.every(control => matches(row, control));
            row.hidden = !show;
            if (show) {
                visible++;
                stockTotal += Number(row.dataset.stock || 0);
                countedTotal += Number(row.dataset.counted || 0);
            }
        });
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
