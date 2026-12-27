document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("formProducto");
    const cancel = document.getElementById("btnCancelarProducto");
    if (form?.dataset.editing === "true") {
        form.hidden = false;
        form.scrollIntoView({ behavior: "smooth", block: "start" });
    }
    cancel?.addEventListener("click", () => {
        window.location.href = "/productos";
    });
});