/* Reports page: charts from GET /api/reports with the same parameters as the page. */
(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", function () {
        setUpPeriodSwitch();

        var trendCanvas = document.getElementById("reportTrendChart");
        var categoryCanvas = document.getElementById("reportCategoryChart");

        ETCharts.fetchJson(trendCanvas.dataset.src)
            .then(function (report) {
                ETCharts.incomeExpenseChart(trendCanvas, report.series, true);
                if (categoryCanvas && report.expenseByCategory.length) {
                    ETCharts.categoryDoughnut(categoryCanvas, report.expenseByCategory);
                }
            })
            .catch(function () {
                ETCharts.showError(trendCanvas, "Could not load chart data.");
            });
    });

    /** Switching the grouping regenerates the report with that period's default date range. */
    function setUpPeriodSwitch() {
        var form = document.getElementById("reportForm");
        form.querySelectorAll("[data-period-radio]").forEach(function (radio) {
            radio.addEventListener("change", function () {
                form.querySelector("#from").value = "";
                form.querySelector("#to").value = "";
                form.submit();
            });
        });
    }
})();
