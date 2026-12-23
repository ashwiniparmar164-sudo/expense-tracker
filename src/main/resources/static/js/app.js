/*
 * Expense Tracker - behaviour shared by every page.
 * No inline scripts are used anywhere, which lets the Content-Security-Policy block them.
 */
(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", function () {
        showFlashToasts();
        setUpDeleteConfirmation();
        setUpPasswordToggles();
        setUpCharacterCounters();
        setUpClientValidation();
    });

    /** Show the success/error notifications rendered by the server. */
    function showFlashToasts() {
        document.querySelectorAll(".toast[data-autoshow]").forEach(function (el) {
            bootstrap.Toast.getOrCreateInstance(el, { delay: 4500 }).show();
        });
    }

    /**
     * Any form with class "js-confirm-delete" asks for confirmation in a modal first.
     * Without JavaScript the form still works, just without the confirmation step.
     */
    function setUpDeleteConfirmation() {
        var modalEl = document.getElementById("confirmDeleteModal");
        if (!modalEl) {
            return;
        }
        var modal = bootstrap.Modal.getOrCreateInstance(modalEl);
        var message = document.getElementById("confirmDeleteMessage");
        var confirmButton = document.getElementById("confirmDeleteButton");
        var pendingForm = null;

        document.addEventListener("submit", function (event) {
            var form = event.target;
            if (!form.classList || !form.classList.contains("js-confirm-delete") || form.dataset.confirmed === "true") {
                return;
            }
            event.preventDefault();
            pendingForm = form;
            message.textContent = form.dataset.confirmMessage || "This action cannot be undone.";
            modal.show();
        });

        confirmButton.addEventListener("click", function () {
            if (!pendingForm) {
                return;
            }
            confirmButton.disabled = true;
            pendingForm.dataset.confirmed = "true";
            pendingForm.submit();
        });

        modalEl.addEventListener("hidden.bs.modal", function () {
            pendingForm = null;
            confirmButton.disabled = false;
        });
    }

    function setUpPasswordToggles() {
        document.querySelectorAll("[data-toggle-password]").forEach(function (button) {
            button.addEventListener("click", function () {
                var input = document.querySelector(button.dataset.togglePassword);
                var showing = input.type === "text";
                input.type = showing ? "password" : "text";
                button.querySelector("i").className = showing ? "bi bi-eye" : "bi bi-eye-slash";
                button.setAttribute("aria-label", showing ? "Show password" : "Hide password");
            });
        });
    }

    function setUpCharacterCounters() {
        document.querySelectorAll("[data-counter]").forEach(function (field) {
            var counter = document.querySelector(field.dataset.counter);
            var update = function () { counter.textContent = field.value.length; };
            field.addEventListener("input", update);
            update();
        });
    }

    /** Instant feedback on forms marked "needs-validation". The server validates again regardless. */
    function setUpClientValidation() {
        document.querySelectorAll("form.needs-validation").forEach(function (form) {
            form.addEventListener("submit", function (event) {
                if (!form.checkValidity()) {
                    event.preventDefault();
                    event.stopPropagation();
                }
                form.classList.add("was-validated");
            });
        });
    }
})();
