/*
 * Chart.js helpers shared by the dashboard and reports pages.
 * Exposes window.ETCharts.
 */
(function () {
    "use strict";

    var body = document.body;
    var currency = body.dataset.currency || "INR";
    var locale = body.dataset.locale || "en-IN";

    var COLORS = {
        income: "#10b981",
        incomeSoft: "rgba(16, 185, 129, .85)",
        expense: "#f43f5e",
        expenseSoft: "rgba(244, 63, 94, .85)",
        net: "#4f46e5",
        grid: "#eef1f6",
        text: "#64748b"
    };

    var moneyFormat = new Intl.NumberFormat(locale, { style: "currency", currency: currency, maximumFractionDigits: 2 });
    var compactFormat = new Intl.NumberFormat(locale, { style: "currency", currency: currency, notation: "compact", maximumFractionDigits: 1 });

    if (window.Chart) {
        Chart.defaults.font.family = getComputedStyle(body).fontFamily;
        Chart.defaults.font.size = 12;
        Chart.defaults.color = COLORS.text;
        Chart.defaults.plugins.legend.labels.usePointStyle = true;
        Chart.defaults.plugins.legend.labels.boxWidth = 8;
        Chart.defaults.plugins.tooltip.padding = 10;
        Chart.defaults.plugins.tooltip.cornerRadius = 8;
        Chart.defaults.plugins.tooltip.backgroundColor = "#0f172a";
        Chart.defaults.maintainAspectRatio = false;
    }

    function money(value) {
        return moneyFormat.format(Number(value) || 0);
    }

    /** GET a JSON endpoint with the session cookie. Throws on non-2xx. */
    function fetchJson(url) {
        return fetch(url, { headers: { "Accept": "application/json" }, credentials: "same-origin" })
            .then(function (response) {
                if (!response.ok) {
                    throw new Error("Request failed with status " + response.status);
                }
                return response.json();
            });
    }

    /** Replaces a canvas with a short message when chart data cannot be loaded. */
    function showError(canvas, text) {
        var box = canvas.closest(".chart-box") || canvas.parentElement;
        box.innerHTML = '<div class="h-100 d-flex align-items-center justify-content-center text-muted-2 small">'
            + '<i class="bi bi-exclamation-circle me-2"></i><span></span></div>';
        box.querySelector("span").textContent = text;
    }

    /** Grouped bar chart of income vs expense with an optional net line. */
    function incomeExpenseChart(canvas, periods, withNetLine) {
        var datasets = [
            {
                type: "bar", label: "Income", data: periods.map(function (p) { return p.income; }),
                backgroundColor: COLORS.incomeSoft, borderRadius: 6, maxBarThickness: 28, order: 2
            },
            {
                type: "bar", label: "Expenses", data: periods.map(function (p) { return p.expense; }),
                backgroundColor: COLORS.expenseSoft, borderRadius: 6, maxBarThickness: 28, order: 2
            }
        ];
        if (withNetLine) {
            datasets.push({
                type: "line", label: "Net", data: periods.map(function (p) { return Number(p.income) - Number(p.expense); }),
                borderColor: COLORS.net, backgroundColor: COLORS.net, tension: .35, borderWidth: 2,
                pointRadius: periods.length > 40 ? 0 : 3, order: 1
            });
        }
        return new Chart(canvas, {
            data: { labels: periods.map(function (p) { return p.label; }), datasets: datasets },
            options: {
                interaction: { mode: "index", intersect: false },
                plugins: {
                    legend: { position: "top", align: "end" },
                    tooltip: { callbacks: { label: function (ctx) { return " " + ctx.dataset.label + ": " + money(ctx.parsed.y); } } }
                },
                scales: {
                    x: { grid: { display: false }, ticks: { maxRotation: 0, autoSkip: true, maxTicksLimit: 12 } },
                    y: { beginAtZero: true, grid: { color: COLORS.grid }, border: { display: false },
                         ticks: { callback: function (v) { return compactFormat.format(v); } } }
                }
            }
        });
    }

    /** Doughnut chart of category totals. Items: {name, color, total, percentage}. */
    function categoryDoughnut(canvas, items) {
        return new Chart(canvas, {
            type: "doughnut",
            data: {
                labels: items.map(function (c) { return c.name; }),
                datasets: [{
                    data: items.map(function (c) { return c.total; }),
                    backgroundColor: items.map(function (c) { return c.color; }),
                    borderColor: "#fff", borderWidth: 3, hoverOffset: 6
                }]
            },
            options: {
                cutout: "68%",
                plugins: {
                    legend: { display: false },
                    tooltip: { callbacks: { label: function (ctx) {
                        var item = items[ctx.dataIndex];
                        return " " + item.name + ": " + money(item.total) + " (" + item.percentage + "%)";
                    } } }
                }
            }
        });
    }

    window.ETCharts = {
        money: money,
        fetchJson: fetchJson,
        showError: showError,
        incomeExpenseChart: incomeExpenseChart,
        categoryDoughnut: categoryDoughnut
    };
})();
