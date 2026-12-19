(() => {
  'use strict';
  document.querySelectorAll('[data-confirm]').forEach(el => {
    el.addEventListener(el.tagName === 'FORM' ? 'submit' : 'click', e => {
      if (!window.confirm(el.dataset.confirm)) e.preventDefault();
    });
  });
  document.querySelector('[data-print]')?.addEventListener('click', () => window.print());
  const error = document.querySelector('#form-error');
  if (error) error.focus();
  const picker = document.querySelector('#assetPicker');
  if (picker) {
    const checks = [...picker.querySelectorAll('.asset-check')];
    const update = () => {
      document.querySelector('#selectionCount').textContent = checks.filter(c => c.checked).length + ' / 100';
      checks.forEach(c => { document.getElementById('selected-' + c.value).hidden = !c.checked; });
    };
    checks.forEach(c => c.addEventListener('change', () => {
      if (checks.filter(x => x.checked).length > 100) { c.checked = false; alert('Tối đa 100 tài sản mỗi phiếu.'); }
      update();
    }));
    document.querySelectorAll('[data-remove-asset]').forEach(b => b.addEventListener('click', () => {
      checks.find(c => c.value === b.dataset.removeAsset).checked = false; update();
    }));
    const rows = [...picker.tBodies[0].rows], search = document.querySelector('#assetSearch');
    const category = document.querySelector('#assetCategory');
    [...new Set(rows.map(r => r.dataset.category))].sort().forEach(name => category.add(new Option(name, name)));
    let page = 1;
    const render = () => {
      const filtered = rows.filter(r => r.textContent.toLocaleLowerCase('vi').includes(search.value.toLocaleLowerCase('vi')) && (!category.value || r.dataset.category === category.value));
      const pages = Math.max(1, Math.ceil(filtered.length / 10)); page = Math.min(page, pages);
      rows.forEach(r => { r.hidden = true; }); filtered.slice((page - 1) * 10, page * 10).forEach(r => { r.hidden = false; });
      document.querySelector('#assetPage').textContent = page + ' / ' + pages;
      document.querySelector('#assetPrev').disabled = page <= 1; document.querySelector('#assetNext').disabled = page >= pages;
    };
    search.addEventListener('input', () => { page = 1; render(); });
    category.addEventListener('change', () => { page = 1; render(); });
    document.querySelector('#assetPrev').addEventListener('click', () => { page--; render(); });
    document.querySelector('#assetNext').addEventListener('click', () => { page++; render(); });
    render(); update();
  }
  document.querySelector('#eventFilter')?.addEventListener('change', e => {
    document.querySelectorAll('[data-event]').forEach(row => { row.hidden = !!e.target.value && row.dataset.event !== e.target.value; });
  });
})();
