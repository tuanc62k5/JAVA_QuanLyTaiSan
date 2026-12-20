(() => {
  const form = document.getElementById('thanhly-form');
  const rows = Array.from(form.querySelectorAll('[data-asset]'));
  const search = form.querySelector('#timTaiSan');
  const total = form.querySelector('#tongGiaTri');
  const currency = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 2 });

  function update() {
    let count = 0;
    let amount = 0;
    const query = search.value.trim().toLocaleLowerCase('vi');
    for (const row of rows) {
      const box = row.querySelector('input[type="checkbox"]');
      const label = row.querySelector('label').textContent.toLocaleLowerCase('vi');
      row.hidden = !box.checked && !label.includes(query);
      for (const field of row.querySelectorAll('.form-control')) {
        field.disabled = !box.checked;
        field.required = box.checked && !field.name.startsWith('ghiChu_');
      }
      if (box.checked) {
        count++;
        amount += Math.round((row.querySelector('input[type="number"]').valueAsNumber || 0) * 100);
      }
    }
    total.textContent = count + ' tài sản · Tổng giá trị ' + currency.format(amount / 100) + ' đ';
    form.querySelector('#no-assets').hidden = rows.some(row => !row.hidden);
  }

  form.addEventListener('input', update);
  search.addEventListener('keydown', event => {
    if (event.key === 'Enter') event.preventDefault();
  });
  update();
})();
