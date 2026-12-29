// Keeps the "Select All" checkbox and the resource checkboxes of the current page in step.
(() => {
    const selectAll = document.getElementById('select-all');
    if (!selectAll) return;
    const boxes = [...document.querySelectorAll('#add-to-edition input[name="resourceIds"]')];
    const sync = () => {
        const checked = boxes.filter(box => box.checked).length;
        selectAll.checked = checked === boxes.length;
        selectAll.indeterminate = checked > 0 && checked < boxes.length;
    };
    selectAll.addEventListener('change', () => {
        boxes.forEach(box => { box.checked = selectAll.checked; });
        sync();
    });
    boxes.forEach(box => box.addEventListener('change', sync));
    // The browser may restore earlier selections when navigating back.
    window.addEventListener('pageshow', sync);
})();
