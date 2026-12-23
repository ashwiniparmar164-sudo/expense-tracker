/* Category page: one modal used for both "create" and "edit". */
(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", function () {
        var modalEl = document.getElementById("categoryModal");
        var modal = bootstrap.Modal.getOrCreateInstance(modalEl);
        var form = document.getElementById("categoryForm");
        var baseAction = form.dataset.actionBase;
        var title = document.getElementById("categoryModalTitle");
        var submit = document.getElementById("categorySubmit");
        var nameInput = document.getElementById("categoryName");
        var typeSelect = document.getElementById("categoryType");
        var typeHidden = document.getElementById("categoryTypeHidden");
        var typeHint = document.getElementById("categoryTypeHint");
        var colorInput = document.getElementById("categoryColor");
        var preview = document.getElementById("categoryPreview");
        var previewName = document.getElementById("categoryPreviewName");

        function selectIcon(icon) {
            var radio = form.querySelector('input[name="icon"][value="' + CSS.escape(icon) + '"]')
                || form.querySelector('input[name="icon"]');
            radio.checked = true;
        }

        function updatePreview() {
            var color = colorInput.value;
            var icon = form.querySelector('input[name="icon"]:checked');
            preview.style.background = color + "1a";
            preview.style.color = color;
            preview.innerHTML = "";
            var i = document.createElement("i");
            i.className = "bi bi-" + (icon ? icon.value : "tag");
            preview.appendChild(i);
            previewName.textContent = nameInput.value.trim() || "Category name";
        }

        function lockType(locked, value) {
            typeSelect.value = value;
            typeSelect.disabled = locked;
            typeHint.classList.toggle("d-none", !locked);
            if (locked) {
                typeHidden.name = "type";
                typeHidden.value = value;
            } else {
                typeHidden.removeAttribute("name");
            }
        }

        document.querySelectorAll("[data-category-new]").forEach(function (button) {
            button.addEventListener("click", function () {
                form.action = baseAction;
                title.textContent = "New category";
                submit.textContent = "Create category";
                nameInput.value = "";
                colorInput.value = "#6366f1";
                lockType(false, button.dataset.type || "EXPENSE");
                selectIcon("tag");
                updatePreview();
                modal.show();
            });
        });

        document.querySelectorAll("[data-category-edit]").forEach(function (button) {
            button.addEventListener("click", function () {
                var d = button.dataset;
                form.action = baseAction + "/" + encodeURIComponent(d.id);
                title.textContent = "Edit category";
                submit.textContent = "Save changes";
                nameInput.value = d.name;
                colorInput.value = d.color;
                lockType(true, d.type);
                selectIcon(d.icon);
                updatePreview();
                modal.show();
            });
        });

        nameInput.addEventListener("input", updatePreview);
        colorInput.addEventListener("input", updatePreview);
        form.querySelectorAll('input[name="icon"]').forEach(function (r) { r.addEventListener("change", updatePreview); });

        modalEl.addEventListener("shown.bs.modal", function () { nameInput.focus(); });

        form.addEventListener("submit", function (event) {
            if (!nameInput.value.trim()) {
                event.preventDefault();
                nameInput.classList.add("is-invalid");
                nameInput.focus();
            }
        });
        nameInput.addEventListener("input", function () { nameInput.classList.remove("is-invalid"); });
    });
})();
