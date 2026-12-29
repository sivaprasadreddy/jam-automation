// Shows that a slow form is being processed and prevents submitting it twice.
(() => {
    const forms = [...document.querySelectorAll('form[data-busy-label]')];
    const button = form => form.querySelector('button[type="submit"]');
    forms.forEach(form => form.addEventListener('submit', () => {
        const submit = button(form);
        submit.dataset.label = submit.textContent;
        submit.textContent = form.dataset.busyLabel;
        submit.disabled = true;
    }));
    // The browser may restore the page as it was left when navigating back.
    window.addEventListener('pageshow', () => forms.forEach(form => {
        const submit = button(form);
        if (submit.dataset.label) submit.textContent = submit.dataset.label;
        submit.disabled = false;
    }));
})();
