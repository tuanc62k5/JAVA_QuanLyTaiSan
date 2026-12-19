<%@ page pageEncoding="UTF-8" %>
<%@ include file="top.jspf" %>
<div class="kk-metrics">
 <div class="card"><span>Tổng số đợt</span><strong>${stats.tong}</strong><i class="bi bi-clipboard-data" aria-hidden="true"></i></div>
 <div class="card"><span>Đang kiểm kê / bổ sung</span><strong>${stats.dangKiem}</strong><i class="bi bi-search" aria-hidden="true"></i></div>
 <div class="card"><span>Chờ duyệt</span><strong>${stats.choDuyet}</strong><i class="bi bi-hourglass-split" aria-hidden="true"></i></div>
 <div class="card"><span>Đã hoàn thành</span><strong>${stats.hoanThanh}</strong><i class="bi bi-check2-circle" aria-hidden="true"></i></div>
</div>
<section class="card"><div class="card-body pt-4">
 <form method="get" action="${kkUrl}" class="row g-3 align-items-end kk-filters">
  <div class="col-lg-3"><label for="q" class="form-label">Tìm đợt kiểm kê</label><input id="q" name="q" class="form-control" maxlength="100" placeholder="Mã phiếu, tên đợt" value="<c:out value='${param.q}' />"></div>
  <div class="col-lg-2"><label for="status" class="form-label">Trạng thái</label><select id="status" name="status" class="form-select"><option value="">Tất cả</option><c:forEach var="s" items="${states}"><option value="${s.key}" ${param.status == s.key ? 'selected' : ''}><c:out value="${s.value}" /></option></c:forEach></select></div>
  <div class="col-lg-3"><label for="dept" class="form-label">Phòng ban</label><select id="dept" name="dept" class="form-select"><option value="">Tất cả</option><c:forEach var="b" items="${departments}"><option value="${b.PB_ID}" ${param.dept == b.PB_ID ? 'selected' : ''}><c:out value="${b.PB_TenPhongBan}" /></option></c:forEach></select></div>
  <div class="col-lg-2"><label for="from" class="form-label">Từ ngày</label><input id="from" name="from" type="date" class="form-control" value="<c:out value='${param.from}' />"></div>
  <div class="col-lg-2"><label for="to" class="form-label">Đến ngày</label><input id="to" name="to" type="date" class="form-control" value="<c:out value='${param.to}' />"></div>
  <div class="col-12 d-flex gap-2"><button class="btn btn-primary">Lọc kết quả</button><a class="btn btn-outline-secondary" href="${kkUrl}">Xóa bộ lọc</a><span class="ms-auto align-self-center text-muted">${data.total} đợt kiểm kê</span></div>
 </form>
 <div class="table-responsive"><table class="table table-hover align-middle kk-table"><thead><tr><th>Đợt kiểm kê</th><th>Phạm vi</th><th>Ngày kiểm kê</th><th>Người kiểm kê</th><th>Tiến độ</th><th>Trạng thái</th><th><span class="visually-hidden">Thao tác</span></th></tr></thead><tbody>
  <c:forEach var="r" items="${data.rows}"><tr>
   <td><a class="fw-semibold" href="${kkUrl}?action=detail&amp;id=${r.KK_ID}"><c:out value="${r.KK_MaPhieu}" /></a><div><c:out value="${r.KK_TenDot}" /></div><c:if test="${r.KK_LaDuLieuCu == 1}"><small class="text-muted">Hồ sơ lịch sử</small></c:if></td>
   <td><c:out value="${labels[r.KK_LoaiPhamVi]}" default="${r.KK_LoaiPhamVi}" /><div class="text-muted"><c:out value="${r.phongBan}" /></div></td>
   <td><c:out value="${r.KK_NgayKiemKe}" /></td><td><c:out value="${r.nguoiKiemKe}" /></td>
   <td><span>${r.daKiem} / ${r.tong} tài sản</span><div class="kk-progress" role="progressbar" aria-label="Tài sản đã kiểm tra" aria-valuenow="${r.daKiem}" aria-valuemin="0" aria-valuemax="${r.tong == 0 ? 1 : r.tong}"><span style="width:${r.tong == 0 ? 0 : r.daKiem * 100 / r.tong}%"></span></div><small class="text-muted">${r.chenhLech} chênh lệch</small></td>
   <td><span class="kk-status kk-${r.KK_TrangThai}"><c:out value="${labels[r.KK_TrangThai]}" default="${r.KK_TrangThai}" /></span></td><td><a class="btn btn-sm btn-outline-primary" href="${kkUrl}?action=detail&amp;id=${r.KK_ID}">Chi tiết</a></td>
  </tr></c:forEach>
  <c:if test="${empty data.rows}"><tr><td colspan="7" class="kk-empty"><i class="bi bi-clipboard" aria-hidden="true"></i><p>Chưa có đợt kiểm kê phù hợp.</p><a href="${kkUrl}?action=new">Lập đợt kiểm kê đầu tiên</a></td></tr></c:if>
 </tbody></table></div>
 <nav class="d-flex justify-content-between align-items-center" aria-label="Phân trang"><span>Trang ${data.page} / ${data.pages}</span><div class="d-flex gap-2">
 <c:if test="${data.page > 1}"><c:url var="prev" value="/admin/kiemke"><c:param name="q" value="${param.q}" /><c:param name="status" value="${param.status}" /><c:param name="dept" value="${param.dept}" /><c:param name="from" value="${param.from}" /><c:param name="to" value="${param.to}" /><c:param name="page" value="${data.page - 1}" /></c:url><a class="btn btn-outline-secondary btn-sm" href="<c:out value='${prev}' />">Trang trước</a></c:if>
 <c:if test="${data.page < data.pages}"><c:url var="next" value="/admin/kiemke"><c:param name="q" value="${param.q}" /><c:param name="status" value="${param.status}" /><c:param name="dept" value="${param.dept}" /><c:param name="from" value="${param.from}" /><c:param name="to" value="${param.to}" /><c:param name="page" value="${data.page + 1}" /></c:url><a class="btn btn-outline-secondary btn-sm" href="<c:out value='${next}' />">Trang sau</a></c:if>
 </div></nav>
</div></section>
<%@ include file="bottom.jspf" %>
