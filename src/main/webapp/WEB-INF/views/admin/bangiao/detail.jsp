<%@ page pageEncoding="UTF-8" %>
<%@ include file="top.jspf" %>
<c:set var="type" value="${receipt.CP_LoaiPhieu}" />
<c:set var="status" value="${receipt.CP_TrangThai}" />
<c:set var="statusTone" value="${status == 'DaBanGiao' or status == 'DaCapPhat' ? 'green' : status == 'ChoXacNhan' ? 'amber' : status == 'DaHuy' ? 'red' : status == 'Nhap' ? 'blue' : 'slate'}" />
<section class="bg-receipt-banner" aria-label="Nhận diện phiếu">
  <span class="bg-detail-icon bg-tone-blue" aria-hidden="true"><i class="bi bi-file-earmark-text"></i></span>
  <div class="bg-receipt-identity">
    <h2>${type == 'Giao' ? 'Phiếu cấp phát' : type == 'ThuHoi' ? 'Phiếu thu hồi' : type == 'ChuyenGiao' ? 'Phiếu chuyển giao' : 'Phiếu cấp phát lịch sử'}</h2>
    <div class="bg-receipt-number">
      <strong id="receipt-number" title="<c:out value='${receipt.CP_MaPhieu}' />"><c:out value="${receipt.CP_MaPhieu}" /></strong>
      <button class="btn btn-sm btn-outline-primary bg-copy-code no-print" type="button" data-copy-receipt hidden aria-label="Sao chép mã phiếu" title="Sao chép mã phiếu"><i class="bi bi-files" aria-hidden="true"></i></button>
      <span class="visually-hidden" role="status" data-copy-result></span>
    </div>
  </div>
  <div class="bg-receipt-meta">
    <span class="bg-detail-badge bg-tone-${statusTone}"><i class="bi ${statusTone == 'green' ? 'bi-check-circle' : 'bi-info-circle'}" aria-hidden="true"></i> <c:out value="${empty labels[status] ? status : labels[status]}" default="Chưa xác định" /></span>
    <small>Ngày lập: <c:out value="${empty receipt.createdText ? '—' : receipt.createdText}" /></small>
  </div>
</section>

<c:if test="${status == 'Nhap' and type == 'Giao'}">
  <div class="bg-receipt-actions bg-draft-actions no-print">
    <a class="btn btn-outline-primary" href="${bgUrl}?action=edit&amp;id=${receipt.CP_ID}"><i class="bi bi-pencil-square" aria-hidden="true"></i> Sửa / Xác nhận nháp</a>
    <form action="${bgUrl}" method="post" data-confirm="Hủy phiếu nháp này?">
      <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.banGiaoCsrf}' />">
      <input type="hidden" name="action" value="cancel">
      <input type="hidden" name="id" value="${receipt.CP_ID}">
      <input type="hidden" name="version" value="${receipt.CP_PhienBan}">
      <input type="hidden" name="requestKey" value="${requestKey}">
      <button class="btn btn-outline-danger" type="submit"><i class="bi bi-x-circle" aria-hidden="true"></i> Hủy nháp</button>
    </form>
  </div>
</c:if>

<div class="bg-receipt-overview">
  <section class="bg-detail-panel">
    <h2><i class="bi bi-info-circle" aria-hidden="true"></i> Thông tin phiếu</h2>
    <c:set var="actualLabel" value="${type == 'ThuHoi' ? 'Ngày thu hồi thực tế' : type == 'ChuyenGiao' ? 'Ngày chuyển giao thực tế' : 'Ngày bàn giao thực tế'}" />
    <c:set var="fields" value="${[
       ['person','Người giao',receipt.nguoiGiao],
       ['person-check','Người nhận ghi trên phiếu',receipt.CP_NguoiNhan],
       ['building','Phòng ban',receipt.phongBan],
       ['people','Đối tượng trách nhiệm',labels[receipt.CP_LoaiDoiTuong]],
       ['calendar','Ngày dự kiến',receipt.plannedText],
       ['calendar-check',actualLabel,receipt.actualText],
       ['calendar-event','Hạn trả',receipt.dueText],
       ['bullseye','Mục đích',receipt.CP_LyDo],
       ['card-text','Ghi chú',receipt.CP_GhiChu]
    ]}" />
    <dl class="bg-receipt-fields">
      <c:forEach var="f" items="${fields}">
        <div><dt><i class="bi bi-${f[0]}" aria-hidden="true"></i> ${f[1]}</dt><dd><c:out value="${empty f[2] ? '—' : f[2]}" /></dd></div>
      </c:forEach>
    </dl>
  </section>
  <section class="bg-detail-panel bg-responsibility-summary no-print">
    <h2><i class="bi bi-bar-chart" aria-hidden="true"></i> Tổng hợp trách nhiệm</h2>
    <c:set var="metrics" value="${[
       ['total','box-seam','blue','Tổng tài sản',lines.size()],
       ['returned','check-circle','green','Đã thu hồi',returnedCount],
       ['transferred','arrow-left-right','purple','Đã chuyển giao',transferredCount],
       ['holding','person-check','blue','Đang giữ',holdingCount],
       ['review','exclamation-circle','amber','Cần đối soát',reviewCount]
    ]}" />
    <div class="bg-receipt-metrics">
      <c:forEach var="m" items="${metrics}">
        <div class="bg-receipt-metric" data-metric="${m[0]}"><span class="bg-detail-icon bg-tone-${m[2]}"><i class="bi bi-${m[1]}" aria-hidden="true"></i></span><div>${m[3]}<strong>${m[4]}</strong></div></div>
      </c:forEach>
    </div>
    <c:if test="${reviewCount gt 0}"><p class="bg-receipt-note">Dòng đang giữ vẫn có thể cần đối soát nếu hiện trạng tài sản không khớp hồ sơ.</p></c:if>
  </section>
</div>

<section class="bg-detail-panel bg-receipt-assets">
  <h2><i class="bi bi-layers" aria-hidden="true"></i> Danh sách tài sản (${lines.size()})</h2>
  <div class="table-responsive bg-receipt-scroll" role="region" aria-label="Danh sách tài sản" tabindex="0">
    <table class="table align-middle table-hover mb-0">
      <thead><tr><th scope="col">#</th><th scope="col">Mã tài sản</th><th scope="col">Tên tài sản</th><th scope="col">Tình trạng khi giao</th><th scope="col">Tình trạng nhận lại</th><th scope="col">Phụ kiện / Ghi chú</th><th scope="col">Trách nhiệm</th><th scope="col" class="no-print">Thao tác</th></tr></thead>
      <tbody>
      <c:forEach var="d" items="${lines}" varStatus="row">
        <c:set var="state" value="${d.CTCP_TrangThai}" />
        <c:set var="lineLabel" value="${d.activeHolding == 1 ? 'Đang giữ' : state == 'DangHieuLuc' or empty state ? 'Chưa xác minh' : labels[state]}" />
        <c:set var="lineTone" value="${state == 'DaThuHoi' or state == 'DaNhan' ? 'green' : state == 'DaChuyenGiao' ? 'purple' : d.activeHolding == 1 ? 'blue' : d.needsReview == 1 ? 'amber' : 'slate'}" />
        <c:set var="assetCode" value="${empty d.CTCP_MaTaiSanSnapshot ? d.TS_MaTaiSan : d.CTCP_MaTaiSanSnapshot}" />
        <tr data-line="${d.CTCP_ID}">
          <td>${row.count}</td>
          <td><a class="bg-asset-code" href="${pageContext.request.contextPath}/admin/taisan?action=detail&amp;id=${d.TS_ID}"><c:out value="${assetCode}" /></a></td>
          <td>
            <c:out value="${empty d.CTCP_TenTaiSanSnapshot ? d.TS_TenTaiSan : d.CTCP_TenTaiSanSnapshot}" />
            <c:if test="${not empty d.CTCP_DongNguonID}"><small>Dòng nguồn #${d.CTCP_DongNguonID}</small></c:if>
          </td>
          <c:forEach var="condition" items="${[d.CTCP_TinhTrangKhiGiao, d.CTCP_TinhTrangKhiThuHoi]}">
            <td><c:choose>
              <c:when test="${empty condition}">—</c:when>
              <c:otherwise><span class="bg-detail-badge bg-tone-${condition == 'Tot' or condition == 'Moi' ? 'green' : condition == 'Hong' or condition == 'Mat' ? 'red' : 'amber'}"><c:out value="${empty labels[condition] ? condition : labels[condition]}" /></span></c:otherwise>
            </c:choose></td>
          </c:forEach>
          <td><c:out value="${empty d.CTCP_PhuKienSnapshot ? '—' : d.CTCP_PhuKienSnapshot}" /><c:if test="${not empty d.CTCP_GhiChu}"><small><c:out value="${d.CTCP_GhiChu}" /></small></c:if></td>
          <td>
            <span class="bg-detail-badge bg-tone-${lineTone}"><c:out value="${empty lineLabel ? state : lineLabel}" /></span>
            <c:if test="${d.needsReview == 1 and d.activeHolding == 1}"><small class="bg-review-label">Cần đối soát</small></c:if>
            <c:if test="${(state == 'DaThuHoi' or state == 'DaNhan') and not empty d.returnedText}"><small>Thu hồi: ${d.returnedText}</small></c:if>
            <c:if test="${state == 'DaChuyenGiao' and not empty d.endedText}"><small>Kết thúc giữ: ${d.endedText}</small></c:if>
          </td>
          <td class="no-print">
            <div class="bg-receipt-row-actions">
              <a class="btn btn-outline-primary btn-sm" href="${bgUrl}?action=history&amp;asset=${d.TS_ID}" title="Xem lịch sử tài sản"><i class="bi bi-eye" aria-hidden="true"></i> Xem</a>
              <c:if test="${d.activeHolding == 1}">
                <a class="btn btn-outline-secondary btn-sm" href="${bgUrl}?action=return&amp;line=${d.CTCP_ID}">Thu hồi</a>
                <c:if test="${d.canTransfer}"><a class="btn btn-outline-secondary btn-sm" href="${bgUrl}?action=transfer&amp;line=${d.CTCP_ID}">Chuyển giao</a></c:if>
                <a class="btn btn-outline-secondary btn-sm" href="${bgUrl}?action=incident&amp;line=${d.CTCP_ID}">Sự việc</a>
              </c:if>
              <c:if test="${d.needsReview == 1 and (empty state or state == 'DangHieuLuc' or state == 'CanDoiSoat' or state == 'MauThuan')}">
                <a class="btn btn-outline-warning btn-sm" href="${bgUrl}?action=reconcile&amp;line=${d.CTCP_ID}">Đối soát</a>
              </c:if>
            </div>
          </td>
        </tr>
      </c:forEach>
      <c:if test="${empty lines}"><tr><td colspan="7" class="text-center text-muted py-4">Phiếu chưa có tài sản.</td><td class="no-print"></td></tr></c:if>
      </tbody>
    </table>
  </div>
</section>

<section class="bg-detail-panel bg-receipt-history no-print">
  <h2><i class="bi bi-clock-history" aria-hidden="true"></i> Lịch sử xử lý phiếu</h2>
  <c:choose>
    <c:when test="${empty events}"><p class="text-muted mb-0">Chưa có nhật ký được ghi nhận.</p></c:when>
    <c:otherwise>
      <ol class="bg-receipt-timeline">
        <c:forEach var="e" items="${events}">
          <c:set var="kind" value="${e.SK_Loai}" />
          <c:set var="eventTone" value="${kind == 'BanGiao' or kind == 'XacNhanGiao' or kind == 'ThuHoi' or kind == 'XacNhanThuHoi' ? 'green' : kind == 'ChuyenGiao' ? 'purple' : kind == 'HuyNhap' ? 'red' : kind == 'GuiXacNhan' ? 'blue' : 'slate'}" />
          <li data-event="<c:out value='${kind}' />">
            <span class="bg-detail-icon bg-tone-${eventTone}" aria-hidden="true"><i class="bi ${eventTone == 'green' ? 'bi-check-circle' : eventTone == 'purple' ? 'bi-arrow-left-right' : eventTone == 'red' ? 'bi-x-circle' : kind == 'LapNhap' ? 'bi-plus-lg' : 'bi-file-earmark-text'}"></i></span>
            <div class="bg-receipt-event bg-tone-${eventTone}">
              <div class="bg-event-heading"><h3><c:out value="${empty eventTypes[kind] ? 'Sự kiện nghiệp vụ' : eventTypes[kind]}" /></h3><span title="Giờ Việt Nam (UTC+7)"><c:out value="${empty e.timeText ? '—' : e.timeText}" /></span></div>
              <p><c:out value="${empty e.SK_NguoiThucHienSnapshot ? '—' : e.SK_NguoiThucHienSnapshot}" /><c:if test="${not empty e.SK_LyDo}"> <span aria-hidden="true">·</span> <c:out value="${e.SK_LyDo}" /></c:if></p>
              <c:if test="${not empty e.SK_Truoc or not empty e.SK_Sau}">
                <details data-event-diff>
                  <summary>Giá trị trước / sau</summary>
                  <div class="table-responsive">
                    <table class="table table-sm bg-event-diff">
                      <thead><tr><th scope="col">Trường thay đổi</th><th scope="col">Giá trị trước</th><th scope="col">Giá trị sau</th></tr></thead>
                      <tbody><tr><th scope="row">Nội dung ghi nhận</th><td><pre data-before><c:out value="${e.SK_Truoc}" /></pre></td><td><pre data-after><c:out value="${e.SK_Sau}" /></pre></td></tr></tbody>
                    </table>
                  </div>
                </details>
              </c:if>
            </div>
          </li>
        </c:forEach>
      </ol>
    </c:otherwise>
  </c:choose>
</section>

<script src="<c:url value='/assets/js/bangiao-detail.js' />" defer></script>
<%@ include file="bottom.jspf" %>
