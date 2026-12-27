document.addEventListener("DOMContentLoaded", () => {

    const menuToggle = document.getElementById("menuToggle");
    const backdrop = document.getElementById("drawerBackdrop");
    const sidebar = document.getElementById("appSidebar");

    if (!menuToggle || !backdrop || !sidebar) {
        return;
    }

    function openDrawer() {
        document.body.classList.add("drawer-open");
        menuToggle.setAttribute("aria-expanded", "true");
        menuToggle.setAttribute("aria-label", "Cerrar menú");
    }

    function closeDrawer() {
        document.body.classList.remove("drawer-open");
        menuToggle.setAttribute("aria-expanded", "false");
        menuToggle.setAttribute("aria-label", "Abrir menú");
    }

    menuToggle.addEventListener("click", () => {
        const isOpen = document.body.classList.contains("drawer-open");

        if (isOpen) {
            closeDrawer();
        } else {
            openDrawer();
        }
    });

    backdrop.addEventListener("click", closeDrawer);

    document.addEventListener("keydown", (event) => {
        if (event.key === "Escape") {
            closeDrawer();
        }
    });

    sidebar.querySelectorAll(".nav-item").forEach(link => {
        link.addEventListener("click", closeDrawer);
    });

    window.addEventListener("resize", () => {
        if (window.innerWidth > 768) {
            closeDrawer();
        }
    });

});