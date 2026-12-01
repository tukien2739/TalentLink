if (typeof Chart !== 'undefined') {
    for (const section of document.querySelectorAll('#dashboard [data-chart]')) {
        const canvas = section.querySelector('canvas');
        if (!canvas) {
            continue;
        }
        const rows = [...section.querySelectorAll('tbody tr')];
        const mode = section.dataset.chart;
        const horizontal = mode === 'horizontal';
        canvas.hidden = false;
        new Chart(canvas, {
            type: horizontal ? 'bar' : mode,
            data: {
                labels: rows.map(row => row.querySelector('th').textContent),
                datasets: [{
                    label: 'Số lượng',
                    data: rows.map(row => Number(row.dataset.total)),
                    borderColor: '#274988',
                    backgroundColor: '#6086c3',
                    borderWidth: 2
                }]
            },
            options: {
                indexAxis: horizontal ? 'y' : 'x',
                responsive: true,
                plugins: {legend: {display: false}},
                scales: {
                    [horizontal ? 'x' : 'y']: {beginAtZero: true, ticks: {precision: 0}}
                }
            }
        });
        section.querySelector('details').open = false;
    }
}
