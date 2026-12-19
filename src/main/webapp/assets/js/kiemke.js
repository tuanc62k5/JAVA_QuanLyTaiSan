document.addEventListener('DOMContentLoaded', () => {
  const scope = document.getElementById('scope');
  const department = document.getElementById('kk-department');
  const updateScope = () => {
    if (!scope || !department) return;
    const enabled = scope.value === 'PhongBan';
    department.hidden = !enabled;
    department.querySelector('select').disabled = !enabled;
    department.querySelector('select').required = enabled;
  };
  scope?.addEventListener('change', updateScope);
  updateScope();
  const found = document.getElementById('found');
  const updateFound = () => {
    if (!found) return;
    const enabled = found.value === '1';
    document.querySelectorAll('.kk-found-field').forEach(group => {
      group.hidden = !enabled;
      group.querySelectorAll('input, select').forEach(input => {
        input.disabled = !enabled;
        input.required = enabled && input.hasAttribute('data-found-required');
      });
    });
  };
  found?.addEventListener('change', updateFound);
  updateFound();
  const workflow = document.getElementById('workflow');
  const reason = document.getElementById('reason');
  const updateReason = () => { if (workflow && reason) reason.required = workflow.value !== 'GuiDuyet'; };
  workflow?.addEventListener('change', updateReason);
  updateReason();
  const handling = document.getElementById('handling');
  const reference = document.getElementById('reference');
  const updateHandling = () => { if (handling && reference) reference.required = handling.value === 'DaXuLy'; };
  handling?.addEventListener('change', updateHandling);
  updateHandling();
  document.getElementById('kk-error')?.focus();
});
