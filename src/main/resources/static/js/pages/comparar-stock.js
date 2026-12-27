document.addEventListener("DOMContentLoaded", () => {
    const panel = document.getElementById("comparisonFilters");
    if (!panel) return;

    const rows = [...document.querySelectorAll(".comparison-row")];
    const controls = [...panel.querySelectorAll("input, select")];
    const visibleCount = document.getElementById("visibleCount");
    const empty = document.getElementById("filterEmpty");
    const numberFormat = new Intl.NumberFormat("es-CL", { minimumFractionDigits: 2, maximumFractionDigits: 3 });

    function matchesText(row, key, query) {
        return !query || (row.dataset[key] || "").toLocaleLowerCase().includes(query.toLocaleLowerCase());
    }

    function matchesNumber(row, key, min, max) {
        const value = Number(row.dataset[key] || 0);
        return (min === "" || value >= Number(min)) && (max === "" || value <= Number(max));
    }

    function applyFilters() {
        const filters = Object.fromEntries(controls.map(control => [control.dataset.filter || `${control.dataset.filterMin ? "min" : "max"}-${control.dataset.filterMin || control.dataset.filterMax}`, control.value.trim()]));
        let visible = 0;
        let stockTotal = 0;
        let countedTotal = 0;
        rows.forEach(row => {
            const matches = matchesText(row, "code", filters.code) &&
                matchesText(row, "product", filters.product) &&
                matchesText(row, "lot", filters.lot) &&
                (!filters.format || (row.dataset.format || "") === filters.format) &&
                (!filters.status || row.dataset.status === filters.status) &&
                matchesNumber(row, "stock", filters["min-stock"] || "", filters["max-stock"] || "") &&
                matchesNumber(row, "counted", filters["min-counted"] || "", filters["max-counted"] || "") &&
                matchesNumber(row, "difference", filters["min-difference"] || "", filters["max-difference"] || "");
            row.hidden = !matches;
            if (matches) {
                visible++;
                stockTotal += Number(row.dataset.stock || 0);
                countedTotal += Number(row.dataset.counted || 0);
            }
        });
        visibleCount.textContent = visible;
        empty.hidden = visible !== 0 || rows.length === 0;
        document.getElementById("totalStockValue").textContent = numberFormat.format(stockTotal);
        document.getElementById("totalCountedValue").textContent = numberFormat.format(countedTotal);
        document.getElementById("totalDifferenceValue").textContent = numberFormat.format(countedTotal - stockTotal);
    }

    controls.forEach(control => control.addEventListener("input", applyFilters));
    document.getElementById("clearComparisonFilters").addEventListener("click", () => {
        controls.forEach(control => { control.value = ""; });
        applyFilters();
    });
    applyFilters();
});
