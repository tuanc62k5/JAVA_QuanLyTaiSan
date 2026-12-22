(() => {
  'use strict';

  const chartLibrary = window.Chart;
  if (typeof chartLibrary !== 'function') return;
  const palette = ['#2563eb', '#10b981', '#f59e0b', '#8b5cf6', '#ef4444', '#0891b2'];
  const trend = document.querySelector('[data-chart="trend"]');
  if (trend) {
    const rows = [...document.querySelectorAll('#trend-data tbody tr')];
    trend.hidden = false;
    new chartLibrary(trend, {
      type: 'bar',
      data: {
        labels: rows.map(row => row.cells[0].textContent.trim()),
        datasets: [
          { label: 'Nhập mới', backgroundColor: palette[0], data: rows.map(row => Number(row.cells[1].textContent)) },
          { label: 'Lượt cấp phát', backgroundColor: palette[1], data: rows.map(row => Number(row.cells[2].textContent)) }
        ]
      },
      options: {
        responsive: true, maintainAspectRatio: false,
        animation: false,
        scales: { y: { beginAtZero: true, ticks: { precision: 0 } }, x: { ticks: { autoSkip: true, maxRotation: 0 } } }
      }
    });
    trend.parentElement.nextElementSibling.open = false;
  }

  for (const canvas of document.querySelectorAll('.dash-donut canvas')) {
    const items = [...document.querySelectorAll('#' + canvas.dataset.chart + '-data li')];
    const colors = items.map((item, i) => {
      const color = palette[i % palette.length];
      item.querySelector('.dash-dot').style.backgroundColor = color;
      return color;
    });
    canvas.hidden = false;
    new chartLibrary(canvas, {
      type: 'doughnut',
      data: {
        labels: items.map(item => item.querySelector('.dash-group-label').textContent.trim()),
        datasets: [{ data: items.map(item => Number(item.dataset.count)), backgroundColor: colors, borderWidth: 1 }]
      },
      options: { responsive: true, maintainAspectRatio: false, cutout: '69%', animation: false, plugins: { legend: { display: false } } },
      plugins: [{
        id: 'dashboardTotal',
        afterDraw(chart) {
          const { ctx, chartArea } = chart;
          if (!chartArea) return;
          ctx.save();
          ctx.fillStyle = '#0f172a';
          ctx.textAlign = 'center';
          ctx.textBaseline = 'middle';
          ctx.font = '700 26px sans-serif';
          ctx.fillText(canvas.parentElement.dataset.center,
            (chartArea.left + chartArea.right) / 2, (chartArea.top + chartArea.bottom) / 2);
          ctx.restore();
        }
      }]
    });
  }
})();
