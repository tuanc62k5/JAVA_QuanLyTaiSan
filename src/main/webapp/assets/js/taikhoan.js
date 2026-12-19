(() => {
  const table = document.querySelector('#account-table[data-paginate="true"]');
  if (!table) return;

  const count = Number(table.dataset.count);
  const dataTable = new simpleDatatables.DataTable(table, {
    searchable: false,
    fixedColumns: false,
    perPage: 10,
    perPageSelect: [10, 20, 50],
    columns: [{ select: 7, sortable: false }],
    labels: {
      perPage: '{select} dòng / trang',
      info: 'Hiển thị {start}–{end} / {rows} tài khoản',
      noRows: 'Không tìm thấy tài khoản phù hợp'
    },
    layout: {
      top: '<span class="account-result-count">' + count + ' tài khoản</span>{select}',
      bottom: '{info}{pager}'
    }
  });

  const region = table.closest('.account-table-scroll');
  region.classList.add('account-table-enhanced');
  const scroll = region.querySelector('.dataTable-container');
  scroll.tabIndex = 0;
  scroll.setAttribute('role', 'region');
  scroll.setAttribute('aria-label', 'Bảng tài khoản');
  region.removeAttribute('tabindex');
  region.querySelector('.dataTable-selector').setAttribute('aria-label', 'Số dòng trên mỗi trang');
  region.querySelector('.dataTable-pagination').setAttribute('aria-label', 'Phân trang tài khoản');

  function labelPagination() {
    const pager = region.querySelector('.dataTable-pagination-list');
    pager.querySelectorAll('[data-page-placeholder]').forEach(item => item.remove());
    if (!pager.children.length) {
      const item = document.createElement('li');
      item.dataset.pagePlaceholder = '';
      const page = document.createElement('span');
      page.className = 'account-current-page';
      page.textContent = '1';
      page.setAttribute('aria-current', 'page');
      item.append(page);
      pager.append(item);
    }
    pager.querySelectorAll('a').forEach(link => {
      const label = link.textContent.trim();
      if (label === '‹') link.setAttribute('aria-label', 'Trang trước');
      if (label === '›') link.setAttribute('aria-label', 'Trang sau');
      if (link.parentElement.classList.contains('active')) link.setAttribute('aria-current', 'page');
    });
    for (const [symbol, label, before] of [['‹', 'Trang trước', true], ['›', 'Trang sau', false]]) {
      if (pager.querySelector('[aria-label="' + label + '"]')) continue;
      const item = document.createElement('li');
      item.dataset.pagePlaceholder = '';
      const button = document.createElement('button');
      button.type = 'button';
      button.disabled = true;
      button.textContent = symbol;
      button.setAttribute('aria-label', label);
      item.append(button);
      if (before) pager.prepend(item);
      else pager.append(item);
    }
  }
  labelPagination();
  dataTable.on('datatable.page', labelPagination);
  dataTable.on('datatable.perpage', labelPagination);

  const dialog = document.querySelector('#account-confirm-dialog');
  if (!window.bootstrap || !dialog) return;
  const modal = new bootstrap.Modal(dialog);
  let pendingForm;
  let trigger;

  table.addEventListener('submit', event => {
    const form = event.target;
    const action = form.dataset.accountConfirm;
    if (!action) return;
    // Giữ confirm của trình duyệt làm phương án dự phòng khi modal không tải.
    event.preventDefault();
    event.stopImmediatePropagation();
    pendingForm = form;
    trigger = event.submitter;
    dialog.querySelector('.modal-title').textContent = action;
    const username = form.closest('tr').querySelector('.account-identity strong').textContent.trim();
    dialog.querySelector('.modal-body').textContent = 'Bạn có chắc muốn ' + action.toLocaleLowerCase('vi') + ' ' + username + '?';
    const confirm = dialog.querySelector('#account-confirm-submit');
    confirm.classList.toggle('btn-danger', action === 'Xóa tài khoản');
    confirm.classList.toggle('btn-primary', action !== 'Xóa tài khoản');
    modal.show(trigger);
  }, true);

  dialog.addEventListener('shown.bs.modal', () => dialog.querySelector('.modal-footer [data-bs-dismiss]').focus());
  dialog.addEventListener('hidden.bs.modal', () => {
    pendingForm = null;
    trigger?.focus();
  });
  dialog.querySelector('#account-confirm-submit').addEventListener('click', () => {
    if (!pendingForm) return;
    const form = pendingForm;
    pendingForm = null;
    HTMLFormElement.prototype.submit.call(form);
  });
})();
