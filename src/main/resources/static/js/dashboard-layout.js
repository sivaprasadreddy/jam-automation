(function () {
    const body = document.body;
    const sidebarToggle = document.querySelector('[data-sidebar-toggle]');
    const userToggle = document.querySelector('[data-user-menu-toggle]');
    const dropdown = document.getElementById('user-dropdown');

    function setSidebar(open) {
        body.classList.toggle('sidebar-open', open);
        if (sidebarToggle) sidebarToggle.setAttribute('aria-expanded', String(open));
    }

    function setDropdown(open) {
        if (!dropdown || !userToggle) return;
        dropdown.hidden = !open;
        userToggle.setAttribute('aria-expanded', String(open));
    }

    sidebarToggle?.addEventListener('click', () => setSidebar(!body.classList.contains('sidebar-open')));
    document.querySelectorAll('[data-sidebar-close]').forEach(el => el.addEventListener('click', () => setSidebar(false)));
    userToggle?.addEventListener('click', e => { e.stopPropagation(); setDropdown(dropdown.hidden); });

    document.addEventListener('click', e => {
        if (dropdown && !dropdown.hidden && !dropdown.contains(e.target)) setDropdown(false);
    });
    document.addEventListener('keydown', e => {
        if (e.key === 'Escape') { setDropdown(false); setSidebar(false); }
    });
})();
