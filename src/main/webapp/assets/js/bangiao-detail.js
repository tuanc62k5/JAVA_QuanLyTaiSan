(() => {
  'use strict';

  const copy = document.querySelector('[data-copy-receipt]');
  const code = document.querySelector('#receipt-number');
  if (copy && code && navigator.clipboard) {
    copy.hidden = false;
    copy.addEventListener('click', async () => {
      const status = document.querySelector('[data-copy-result]');
      try {
        await navigator.clipboard.writeText(code.textContent.trim());
        status.textContent = 'Đã sao chép mã phiếu.';
        copy.title = 'Đã sao chép';
      } catch {
        window.getSelection()?.selectAllChildren(code);
        status.textContent = 'Mã phiếu đã được chọn. Nhấn Ctrl+C để sao chép.';
      }
    });
  }

  const names = {
    CP_ID: 'ID phiếu', CP_MaPhieu: 'Mã phiếu', CP_LoaiPhieu: 'Loại phiếu',
    CP_TrangThai: 'Trạng thái phiếu', CP_NguoiNhanID: 'ID người nhận',
    PB_ID: 'ID phòng ban', CP_PhienBan: 'Phiên bản', CP_LyDo: 'Lý do',
    CP_GhiChu: 'Ghi chú', Dongs: 'Tài sản', TS_ID: 'ID tài sản',
    CTCP_DongNguonID: 'Dòng nguồn', CTCP_TrangThai: 'Trách nhiệm',
    CTCP_TinhTrangKhiGiao: 'Tình trạng giao', CTCP_TinhTrangKhiThuHoi: 'Tình trạng nhận lại',
    CTCP_GhiChu: 'Ghi chú tài sản', NguoiNhanXacMinh: 'Người nhận đã xác minh',
    BanGiaoThucTeUTC: 'Bàn giao thực tế', TS_TinhTrang: 'Tình trạng vật lý', TS_TrangThai: 'Trạng thái sử dụng'
  };
  const values = {
    Nhap: 'Nháp', ChoXacNhan: 'Chờ xác nhận', DaBanGiao: 'Đã bàn giao',
    DaCapPhat: 'Đã cấp phát', DaThuHoi: 'Đã thu hồi', DaHuy: 'Đã hủy',
    DangHieuLuc: 'Đang giữ', DaChuyenGiao: 'Đã chuyển giao', ChoGiao: 'Chờ giao',
    DaNhan: 'Đã tiếp nhận', Giao: 'Cấp phát', ThuHoi: 'Thu hồi', ChuyenGiao: 'Chuyển giao',
    Tot: 'Tốt', Moi: 'Mới', Hong: 'Hư hỏng', Mat: 'Mất', ChuaCapPhat: 'Chưa cấp phát',
    CanBaoTri: 'Cần bảo trì', ThieuPhuKien: 'Thiếu phụ kiện'
  };

  function flatten(value, fields, prefix = '') {
    if (Array.isArray(value) && value.length) {
      value.forEach((item, index) => flatten(item, fields, (prefix || 'Dòng') + ' ' + (index + 1)));
    } else if (value && typeof value === 'object' && Object.keys(value).length) {
      Object.entries(value).forEach(([key, item]) => {
        const label = Object.hasOwn(names, key) ? names[key] : key;
        flatten(item, fields, prefix ? prefix + ' · ' + label : label);
      });
    } else {
      fields.set(prefix || 'Nội dung ghi nhận', value);
    }
  }

  function readSnapshot(text) {
    if (!text.trim()) return { fields: new Map(), structured: false };
    const fields = new Map();
    try {
      const json = JSON.parse(text);
      if (json && typeof json === 'object') {
        flatten(json, fields);
        return { fields, structured: true };
      }
    } catch {
      // Nhật ký mới và một số phiếu cũ lưu diễn giải dạng văn bản.
    }
    fields.set('Nội dung ghi nhận', text.trim());
    return { fields, structured: false };
  }

  function display(value) {
    if (value == null || value === '' || (Array.isArray(value) && !value.length)) return '—';
    if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?Z$/.test(value)) {
      const time = new Date(value);
      if (!Number.isNaN(time.getTime())) {
        return new Intl.DateTimeFormat('vi-VN', {
          timeZone: 'Asia/Ho_Chi_Minh', day: '2-digit', month: '2-digit', year: 'numeric',
          hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23'
        }).format(time);
      }
    }
    return Object.hasOwn(values, value) ? values[value] : String(value);
  }

  for (const details of document.querySelectorAll('[data-event-diff]')) {
    details.addEventListener('toggle', () => {
      if (!details.open || details.dataset.rendered) return;
      details.dataset.rendered = 'true';
      const before = readSnapshot(details.querySelector('[data-before]').textContent);
      const after = readSnapshot(details.querySelector('[data-after]').textContent);
      if (!before.structured && !after.structured) return;
      const body = details.querySelector('tbody');
      body.replaceChildren();
      for (const field of new Set([...before.fields.keys(), ...after.fields.keys()])) {
        const oldValue = before.fields.get(field);
        const newValue = after.fields.get(field);
        if (JSON.stringify(oldValue) === JSON.stringify(newValue)) continue;
        const row = body.insertRow();
        const title = document.createElement('th');
        title.scope = 'row';
        title.textContent = field;
        row.append(title);
        row.insertCell().textContent = display(oldValue);
        row.insertCell().textContent = display(newValue);
      }
      if (!body.rows.length) {
        const cell = body.insertRow().insertCell();
        cell.colSpan = 3;
        cell.textContent = 'Không có giá trị thay đổi trong bản ghi.';
      }
    });
  }
})();
