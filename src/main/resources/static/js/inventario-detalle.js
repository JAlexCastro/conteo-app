document.addEventListener("DOMContentLoaded", () => {
    const input = document.getElementById("buscarConteoProducto");
    if (!input) return;

    const rows = [...document.querySelectorAll(".registro-conteo-row")];
    const count = document.getElementById("conteosVisibles");
    const noMatches = document.getElementById("conteosSinCoincidencias");

    function filterRows() {
        const query = input.value.trim().toLocaleLowerCase();
        let visible = 0;
        rows.forEach(row => {
            const products = row.querySelector(".registro-productos-search")?.textContent || "";
            const matches = !query || products.toLocaleLowerCase().includes(query);
            row.hidden = !matches;
            if (matches) visible++;
        });
        count.textContent = `${visible} de ${rows.length} conteos visibles`;
        noMatches.hidden = rows.length === 0 || visible > 0;
    }

    input.addEventListener("input", filterRows);
    filterRows();
});
