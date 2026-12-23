/* Dashboard charts: loads real data from GET /api/dashboard/charts. */
(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", function () {
        var trendCanvas = document.getElementById("trendChart");
        var distributionCanvas = document.getElementById("distributionChart");

        ETCharts.fetchJson("/api/dashboard/charts")
            .then(function (data) {
                ETCharts.incomeExpenseChart(trendCanvas, data.monthlyTrend, false);
                renderDistribution(distributionCanvas, data.expenseDistribution);
            })
            .catch(function () {
                ETCharts.showError(trendCanvas, "Could not load chart data.");
                ETCharts.showError(distributionCanvas, "Could not load chart data.");
            });
    });

    function renderDistribution(canvas, items) {
        if (!items.length) {
            document.getElementById("distributionWrap").classList.add("d-none");
            document.getElementById("distributionEmpty").classList.remove("d-none");
            return;
        }
        ETCharts.categoryDoughnut(canvas, items);

        // Legend built with DOM methods (textContent), so category names can't inject HTML
        var legend = document.getElementById("distributionLegend");
        items.slice(0, 6).forEach(function (item) {
            var li = document.createElement("li");
            var swatch = document.createElement("span");
            swatch.className = "swatch";
            swatch.style.background = item.color;
            var name = document.createElement("span");
            name.className = "text-truncate";
            name.textContent = item.name;
            var amount = document.createElement("span");
            amount.className = "amt amount";
            amount.textContent = ETCharts.money(item.total);
            var pct = document.createElement("span");
            pct.className = "pct";
            pct.textContent = item.percentage + "%";
            li.append(swatch, name, amount, pct);
            legend.appendChild(li);
        });
    }
})();
