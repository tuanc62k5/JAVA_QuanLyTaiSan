<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ include file="top.jspf" %>
<fmt:setLocale value="vi_VN" scope="page" />

<section class="bg-metrics" aria-label="Thống kê giao nhận">
  <c:forEach var="metric" items="${metrics}">
    <div class="bg-stat bg-metric bg-metric-${metric.key}">
      <span class="bg-metric-icon" aria-hidden="true">
        <c:choose>
          <c:when test="${metric.key=='receipts'}"><i class="bi bi-file-earmark-text"></i></c:when>
          <c:when test="${metric.key=='holdings'}"><i class="bi bi-person-check"></i></c:when>
          <c:when test="${metric.key=='overdue'}"><i class="bi bi-clock-history"></i></c:when>
          <c:otherwise><i class="bi bi-exclamation-triangle"></i></c:otherwise>
        </c:choose>
      </span>
      <div class="bg-metric-content">
        <span class="bg-metric-label"><c:out value="${metric.value}" /></span>
        <strong>${stats[metric.key]}</strong>
      </div>
    </div>
  </c:forEach>
</section>

<section class="card bg-list-card" aria-label="Danh sách giao nhận">
  <div class="card-body">
    <ul class="nav nav-tabs bg-tabs" aria-label="Danh sách nghiệp vụ">
      <c:forEach var="t" items="${tabs}">
        <li class="nav-item">
          <a class="nav-link ${tab==t.key?'active':''}" aria-current="${tab==t.key?'page':'false'}"
             href="${bgUrl}?tab=${t.key}"><c:out value="${t.value}" /></a>
        </li>
      </c:forEach>
    </ul>
    <h2 class="visually-hidden">${tabs[tab]}</h2>
    <c:url var="exportUrl" value="/admin/bangiao">
      <c:param name="tab" value="${tab}" />
      <c:param name="export" value="1" />
      <c:forEach var="f" items="${filters}"><c:param name="${f.key}" value="${f.value}" /></c:forEach>
    </c:url>
    <c:set var="advancedOpen" value="${not empty filters.type or not empty filters.status or not empty filters.from or not empty filters.to or not empty filters.returned or not empty filters.holder or filters.review=='1' or filters.inactive=='1' or filters.locked=='1' or filters.overdue=='1'}" />

    <form method="get" action="${bgUrl}" class="bg-filter-form">
      <input type="hidden" name="tab" value="${tab}">
      <div class="bg-toolbar">
        <div class="bg-search">
          <label for="q" class="visually-hidden">Tìm mã phiếu, tài sản, người nhận</label>
          <i class="bi bi-search" aria-hidden="true"></i>
          <input class="form-control" id="q" name="q" maxlength="100" type="search"
                 value="<c:out value='${filters.q}' />" placeholder="Tìm mã phiếu, tài sản, người nhận">
        </div>
        <div class="bg-department-filter">
          <label for="dept" class="visually-hidden">Phòng ban</label>
          <select id="dept" name="dept" class="form-select">
            <option value="">Tất cả phòng ban</option>
            <c:forEach var="d" items="${departments}">
              <option value="${d.PB_ID}" ${filters.dept==d.PB_ID?'selected':''}><c:out value="${d.PB_TenPhongBan}" /></option>
            </c:forEach>
          </select>
        </div>
        <button class="btn btn-primary bg-search-button" type="submit">Tìm kiếm</button>
        <button type="button" class="btn btn-outline-secondary bg-advanced-button" data-bs-toggle="collapse"
                data-bs-target="#advanced" aria-controls="advanced" aria-expanded="${advancedOpen}">
          <i class="bi bi-funnel" aria-hidden="true"></i> Bộ lọc nâng cao
        </button>
        <a class="btn bg-reset" href="${bgUrl}?tab=${tab}"><i class="bi bi-arrow-clockwise" aria-hidden="true"></i> Đặt lại</a>
        <a class="btn btn-outline-primary bg-export" href="<c:out value='${exportUrl}' />">
          <i class="bi bi-download" aria-hidden="true"></i> Xuất CSV
        </a>
      </div>

      <div class="collapse ${advancedOpen?'show':''}" id="advanced">
        <div class="bg-advanced-panel row g-3">
          <c:if test="${tab=='receipts'}">
            <div class="col-md-4">
              <label for="type" class="form-label">Loại phiếu</label>
              <select class="form-select" name="type" id="type">
                <option value="">Tất cả</option>
                <c:forEach var="v" items="${receiptTypes}"><option value="${v.key}" ${filters.type==v.key?'selected':''}>${v.value}</option></c:forEach>
              </select>
            </div>
            <div class="col-md-4">
              <label for="status" class="form-label">Trạng thái phiếu</label>
              <select class="form-select" name="status" id="status">
                <option value="">Tất cả</option>
                <c:forEach var="v" items="${receiptStates}"><option value="${v.key}" ${filters.status==v.key?'selected':''}>${v.value}</option></c:forEach>
              </select>
            </div>
            <div class="col-md-4">
              <label for="returned" class="form-label">Kết quả thu hồi</label>
              <select name="returned" id="returned" class="form-select">
                <option value="">Tất cả</option>
                <option value="none" ${filters.returned=='none'?'selected':''}>Chưa thu hồi</option>
                <option value="partial" ${filters.returned=='partial'?'selected':''}>Một phần</option>
                <option value="all" ${filters.returned=='all'?'selected':''}>Toàn bộ</option>
              </select>
            </div>
            <div class="col-md-4">
              <label for="from" class="form-label">Từ ngày</label>
              <input type="date" id="from" name="from" class="form-control" value="<c:out value='${filters.from}' />">
            </div>
            <div class="col-md-4">
              <label for="to" class="form-label">Đến ngày</label>
              <input type="date" id="to" name="to" class="form-control" value="<c:out value='${filters.to}' />">
            </div>
          </c:if>
          <c:if test="${tab!='receipts'}">
            <div class="col-md-4">
              <label for="holder" class="form-label">Người chịu trách nhiệm</label>
              <select id="holder" name="holder" class="form-select">
                <option value="">Tất cả</option>
                <c:forEach var="n" items="${people}"><option value="${n.TK_ID}" ${filters.holder==n.TK_ID?'selected':''}><c:out value="${n.TK_HoTen}" /></option></c:forEach>
              </select>
            </div>
          </c:if>
          <div class="col-md-4">
            <label for="sort" class="form-label">Sắp xếp</label>
            <select id="sort" name="sort" class="form-select"><option value="newest">Mới nhất</option><option value="oldest" ${filters.sort=='oldest'?'selected':''}>Cũ nhất</option></select>
          </div>
          <div class="col-md-4">
            <label for="size" class="form-label">Số bản ghi / trang</label> <select name="size" id="size" class="form-select">
							<option value="10" ${size == 10 ? 'selected' : ''}>10</option>
							<option value="20" ${size == 20 ? 'selected' : ''}>20</option>
							<option value="50" ${size == 50 ? 'selected' : ''}>50</option>
						</select>
					</div>
          <div class="col-12 d-flex flex-wrap gap-3 bg-filter-checks">
            <label><input type="checkbox" name="inactive" value="1" ${filters.inactive=='1'?'checked':''}> Phòng ban ngừng hoạt động</label>
            <label><input type="checkbox" name="locked" value="1" ${filters.locked=='1'?'checked':''}> Người nhận bị khóa</label>
            <c:if test="${tab=='receipts'}"><label><input type="checkbox" name="review" value="1" ${filters.review=='1'?'checked':''}> Có dòng cần đối soát</label></c:if>
            <c:if test="${tab=='holdings'}"><label><input type="checkbox" name="overdue" value="1" ${filters.overdue=='1'?'checked':''}> Chỉ quá hạn trả</label></c:if>
          </div>
        </div>
      </div>
    </form>

    <p class="bg-result-count" role="status"><strong>${data.total}</strong> bản ghi phù hợp</p>
    <c:if test="${tab=='review'}">
      <div class="alert alert-warning bg-review-notice"><i class="bi bi-info-circle" aria-hidden="true"></i> Chỉ xác lập trách nhiệm khi có căn cứ. Không suy đoán từ tên hoặc ngày thu hồi để trống.</div>
    </c:if>

    <div class="table-responsive bg-table-scroll" role="region" aria-label="${tabs[tab]}" tabindex="0">
      <table class="table align-middle table-hover bg-table ${tab=='receipts'?'bg-receipt-table':'bg-responsibility-table'}">
        <caption class="visually-hidden">${tabs[tab]} — ${data.total} bản ghi phù hợp</caption>
        <c:if test="${tab=='receipts'}">
          <colgroup><col class="bg-col-code"><col class="bg-col-date"><col class="bg-col-sender"><col class="bg-col-recipient"><col class="bg-col-assets"><col class="bg-col-return"><col class="bg-col-status"><col class="bg-col-actions"></colgroup>
        </c:if>
        <thead>
          <tr>
            <c:choose>
              <c:when test="${tab=='receipts'}">
                <th scope="col">Mã phiếu / Loại</th><th scope="col">Ngày giao nhận</th><th scope="col">Người giao</th><th scope="col">Người nhận / Phòng ban</th><th scope="col" class="text-center">Tài sản</th><th scope="col">Thu hồi</th><th scope="col">Trạng thái</th><th scope="col">Thao tác</th>
              </c:when>
              <c:otherwise>
                <th scope="col">Tài sản / Phiếu</th><th scope="col">Người chịu trách nhiệm</th><th scope="col">Phòng ban</th><th scope="col">Bắt đầu (UTC) / Hạn trả</th><th scope="col">Tình trạng / Sử dụng</th><th scope="col">Trách nhiệm</th><th scope="col">Thao tác</th>
              </c:otherwise>
            </c:choose>
          </tr>
        </thead>
        <tbody>
          <c:forEach var="r" items="${data.rows}">
            <tr>
              <c:choose>
                <c:when test="${tab=='receipts'}">
                  <td class="bg-code">
                    <a class="bg-code-link" href="${bgUrl}?action=detail&amp;id=${r.CP_ID}" title="<c:out value='${r.CP_MaPhieu}' />"><c:out value="${r.CP_MaPhieu}" /></a>
                    <small><c:out value="${empty r.CP_LoaiPhieu?'Phiếu lịch sử':labels[r.CP_LoaiPhieu]}" /></small>
                  </td>
                  <td class="bg-date">
                    <fmt:formatDate value="${empty r.CP_NgayCapPhat?r.CP_NgayDuKien:r.CP_NgayCapPhat}" pattern="dd/MM/yyyy" />
                    <c:if test="${empty r.CP_NgayCapPhat}"><small>Dự kiến</small></c:if>
                  </td>
                  <td><span class="bg-cell-name" title="<c:out value='${r.nguoiGiao}' />"><c:out value="${r.nguoiGiao}" /></span></td>
                  <td><strong class="bg-cell-name" title="<c:out value='${r.CP_NguoiNhan}' />"><c:out value="${r.CP_NguoiNhan}" /></strong><small class="bg-cell-secondary" title="<c:out value='${r.phongBan}' />"><c:out value="${r.phongBan}" /></small></td>
                  <td class="text-center">${r.soTaiSan}</td>
                  <td class="bg-return-result">${r.daThuHoi} / ${r.soTaiSan}<small>Chuyển giao: ${r.daChuyenGiao}</small></td>
                  <td>
                    <c:set var="receiptBadge" value="${r.CP_TrangThai=='DaBanGiao'?'bg-badge-success':r.CP_TrangThai=='DaCapPhat'?'bg-badge-primary':r.CP_TrangThai=='CanDoiSoat' or r.CP_TrangThai=='MauThuan'?'bg-badge-warning':r.CP_TrangThai=='Nhap' or r.CP_TrangThai=='ChoXacNhan'?'bg-badge-primary':'bg-badge-neutral'}" />
                    <span class="badge bg-status ${receiptBadge}"><c:out value="${labels[r.CP_TrangThai]}" default="${r.CP_TrangThai}" /></span>
                  </td>
                  <td>
                    <div class="bg-row-actions">
                      <a class="btn btn-outline-primary btn-sm bg-view-button" href="${bgUrl}?action=detail&amp;id=${r.CP_ID}" title="Xem phiếu"><i class="bi bi-eye" aria-hidden="true"></i> <span class="${r.CP_TrangThai=='Nhap'?'visually-hidden':''}">Xem</span><span class="visually-hidden"> phiếu <c:out value="${r.CP_MaPhieu}" /></span></a>
                      <c:if test="${r.CP_TrangThai=='Nhap'}"><a class="btn btn-outline-secondary btn-sm bg-edit-button" href="${bgUrl}?action=edit&amp;id=${r.CP_ID}" title="Sửa phiếu nháp"><i class="bi bi-pencil-square" aria-hidden="true"></i><span class="visually-hidden">Sửa phiếu <c:out value="${r.CP_MaPhieu}" /></span></a></c:if>
                    </div>
                  </td>
                </c:when>
                <c:otherwise>
                  <td><strong class="bg-cell-name"><c:out value="${r.TS_TenTaiSan}" /></strong><small><c:out value="${r.TS_MaTaiSan}" /> · <a href="${bgUrl}?action=detail&amp;id=${r.CP_ID}" title="<c:out value='${r.CP_MaPhieu}' />"><c:out value="${r.CP_MaPhieu}" /></a></small></td>
                  <td>
                    <strong class="bg-cell-name"><c:out value="${r.nguoiHienTai}" default="Chưa xác minh" /></strong>
                    <small>${r.CP_LoaiDoiTuong=='PhongBan'?'Đại diện phòng ban':'Cá nhân'}</small>
                    <c:if test="${tab=='review'}"><small>Trên phiếu: <c:out value="${r.CP_NguoiNhan}" /></small></c:if>
                  </td>
                  <td><c:out value="${r.phongBan}" /></td>
                  <td class="bg-date">
                    <c:if test="${not empty r.CTCP_BatDauUTC}">
                      <fmt:parseDate value="${fn:substring(r.CTCP_BatDauUTC,0,10)}" pattern="yyyy-MM-dd" var="startDate" />
                      <fmt:formatDate value="${startDate}" pattern="dd/MM/yyyy" />
                    </c:if>
                    <small>Hạn: <c:choose><c:when test="${not empty r.CP_NgayTraDuKien}"><fmt:formatDate value="${r.CP_NgayTraDuKien}" pattern="dd/MM/yyyy" /></c:when><c:otherwise>Không có hạn trả</c:otherwise></c:choose></small>
                    <c:if test="${r.quaHan==1}"><span class="badge bg-status bg-badge-danger">Quá hạn</span></c:if>
                    <c:if test="${tab=='holdings'}"><small>${r.soNgay} ngày sử dụng · ${not empty r.CTCP_DoiSoatUTC?'Đã đối soát':'Bàn giao xác nhận'}</small></c:if>
                  </td>
                  <td><c:out value="${labels[r.TS_TinhTrang]}" default="${r.TS_TinhTrang}" /><small><c:out value="${labels[r.TS_TrangThai]}" default="${r.TS_TrangThai}" /></small></td>
                  <td>
                    <span class="badge bg-status ${tab=='review'?'bg-badge-warning':'bg-badge-success'}">${tab=='review'?'Cần đối soát':'Đang giữ'}</span>
                    <c:if test="${r.TS_TrangThai!='DaCapPhat' and r.CTCP_TrangThai=='DangHieuLuc'}"><small class="text-danger">Mâu thuẫn trạng thái tài sản</small></c:if>
                  </td>
                  <td>
                    <div class="bg-row-actions">
                      <c:if test="${tab=='holdings'}">
                        <a class="btn btn-outline-primary btn-sm" href="${bgUrl}?action=return&amp;line=${r.CTCP_ID}">Thu hồi</a>
                        <a class="btn btn-outline-secondary btn-sm" href="${bgUrl}?action=transfer&amp;line=${r.CTCP_ID}">Chuyển giao</a>
                        <a class="btn btn-outline-secondary btn-sm" href="${bgUrl}?action=incident&amp;line=${r.CTCP_ID}">Sự việc</a>
                      </c:if>
                      <c:if test="${tab=='review'}"><a class="btn btn-outline-warning btn-sm" href="${bgUrl}?action=reconcile&amp;line=${r.CTCP_ID}">Đối soát</a></c:if>
                      <a class="btn btn-outline-secondary btn-sm" href="${bgUrl}?action=history&amp;asset=${r.TS_ID}">Lịch sử</a>
                    </div>
                  </td>
                </c:otherwise>
              </c:choose>
            </tr>
          </c:forEach>
          <c:if test="${empty data.rows}">
            <tr><td colspan="${tab=='receipts'?8:7}" class="bg-empty-state">
              <i class="bi bi-inbox" aria-hidden="true"></i><strong>Không có dữ liệu phù hợp</strong>
              <p>Hãy thử điều chỉnh từ khóa hoặc đặt lại bộ lọc.</p>
              <a class="btn btn-outline-primary btn-sm" href="${bgUrl}?tab=${tab}">Đặt lại bộ lọc</a>
            </td></tr>
          </c:if>
        </tbody>
      </table>
    </div>

    <nav class="bg-pagination" aria-label="Phân trang">
      <span>Hiển thị <strong>${data.total==0?0:(data.page-1)*size+1}–${data.page*size gt data.total?data.total:data.page*size}</strong> / <strong>${data.total}</strong> bản ghi</span>
      <div class="bg-page-buttons">
        <c:choose>
          <c:when test="${data.page>1}">
            <c:url var="previousUrl" value="/admin/bangiao"><c:param name="tab" value="${tab}" /><c:param name="size" value="${size}" /><c:param name="page" value="${data.page-1}" /><c:forEach var="f" items="${filters}"><c:param name="${f.key}" value="${f.value}" /></c:forEach></c:url>
            <a class="btn btn-outline-secondary" href="<c:out value='${previousUrl}' />" aria-label="Trang trước"><i class="bi bi-chevron-left" aria-hidden="true"></i></a>
          </c:when>
          <c:otherwise><button class="btn btn-outline-secondary" type="button" disabled aria-label="Trang trước"><i class="bi bi-chevron-left" aria-hidden="true"></i></button></c:otherwise>
        </c:choose>
        <span class="bg-current-page" aria-current="page" aria-label="Trang ${data.page} trên ${data.pages}">${data.page}</span>
        <c:choose>
          <c:when test="${data.page<data.pages}">
            <c:url var="nextUrl" value="/admin/bangiao"><c:param name="tab" value="${tab}" /><c:param name="size" value="${size}" /><c:param name="page" value="${data.page+1}" /><c:forEach var="f" items="${filters}"><c:param name="${f.key}" value="${f.value}" /></c:forEach></c:url>
            <a class="btn btn-outline-secondary" href="<c:out value='${nextUrl}' />" aria-label="Trang sau"><i class="bi bi-chevron-right" aria-hidden="true"></i></a>
          </c:when>
          <c:otherwise><button class="btn btn-outline-secondary" type="button" disabled aria-label="Trang sau"><i class="bi bi-chevron-right" aria-hidden="true"></i></button></c:otherwise>
        </c:choose>
      </div>
    </nav>
  </div>
</section>
<%@ include file="bottom.jspf" %>
