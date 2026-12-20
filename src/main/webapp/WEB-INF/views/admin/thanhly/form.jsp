<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="editing" value="${p.id > 0}" />
<c:set var="title" value="${editing ? 'Sửa phiếu thanh lý' : 'Lập phiếu thanh lý'}" />
<c:set var="f" value="${empty error ? p : param}" />
<%@ include file="top.jspf" %>
  <section class="section">
    <div class="card">
      <div class="card-body pt-4">
        <h5 class="card-title pt-0">Thông tin phiếu thanh lý</h5>
        <form action="${url}" method="post" class="row g-3" id="thanhly-form">
          <input type="hidden" name="action" value="${editing ? 'edit' : 'create'}">
          <input type="hidden" name="id" value="${p.id}">
          <input type="hidden" name="version" value="<c:out value='${f.version}' />">
          <input type="hidden" name="csrfToken" value="${sessionScope.thanhLyCsrfToken}">
          <div class="col-md-6">
            <label for="maPhieu" class="form-label">Mã phiếu <span class="text-danger">*</span></label>
            <input type="text" id="maPhieu" name="maPhieu" class="form-control" maxlength="30" required
                   value="<c:out value='${f.maPhieu}' />" placeholder="Ví dụ: TL006">
          </div>
          <div class="col-md-6">
            <label for="ngayThanhLy" class="form-label">Ngày thanh lý <span class="text-danger">*</span></label>
            <input type="date" id="ngayThanhLy" name="ngayThanhLy" class="form-control" min="1000-01-01" max="9999-12-31" required
                   value="<c:out value='${f.ngayThanhLy}' />">
          </div>
          <div class="col-md-6">
            <label for="phuongThuc" class="form-label">Phương thức <span class="text-danger">*</span></label>
            <input type="text" id="phuongThuc" name="phuongThuc" class="form-control" maxlength="100" required
                   list="methods" placeholder="Chọn hoặc nhập phương thức" value="<c:out value='${f.phuongThuc}' />">
            <datalist id="methods"><option value="Bán thanh lý"></option><option value="Tiêu hủy"></option><option value="Chuyển nhượng"></option></datalist>
          </div>
          <div class="col-md-6">
            <label for="nguoiLap" class="form-label">Người lập</label>
            <input type="text" id="nguoiLap" class="form-control" readonly value="<c:out value='${editing ? p.nguoiLap : sessionScope.account.hoTen}' />">
          </div>
          <div class="col-md-6">
            <label for="lyDo" class="form-label">Lý do thanh lý <span class="text-danger">*</span></label>
            <textarea id="lyDo" name="lyDo" class="form-control" rows="3" maxlength="4000" required><c:out value="${f.lyDo}" /></textarea>
          </div>
          <div class="col-md-6">
            <label for="ghiChu" class="form-label">Ghi chú</label>
            <textarea id="ghiChu" name="ghiChu" class="form-control" rows="3" maxlength="4000"><c:out value="${f.ghiChu}" /></textarea>
          </div>
          <div class="col-12">
            <h5 class="card-title">Tài sản thanh lý <span class="text-danger">*</span></h5>
            <c:if test="${eligible == 0}">
              <div class="alert alert-warning">Chưa có tài sản đủ điều kiện. Hãy kiểm tra việc thu hồi, bảo trì và các phiếu thanh lý đang chờ duyệt.</div>
            </c:if>
            <div class="row g-2 align-items-center mb-3">
              <div class="col-md-6">
                <label for="timTaiSan" class="visually-hidden">Tìm tài sản</label>
                <input type="search" id="timTaiSan" class="form-control" placeholder="Tìm theo mã, tên hoặc serial" autocomplete="off">
              </div>
              <div class="col-md-6 text-md-end"><strong id="tongGiaTri" aria-live="polite"></strong></div>
            </div>
            <div class="table-responsive">
              <table class="table table-hover align-middle" style="min-width: 740px">
                <thead><tr>
                  <th scope="col">Chọn</th><th scope="col">Tài sản</th><th scope="col" class="text-nowrap">Tình trạng</th>
                  <th scope="col" class="text-nowrap">Giá trị thanh lý (đ)</th><th scope="col" class="text-nowrap">Ghi chú</th>
                </tr></thead>
                <tbody>
                  <c:forEach var="ts" items="${assets}">
                    <c:set var="d" value="${p.chiTiet[ts.id]}" />
                    <c:set var="chosen" value="${selected.contains(ts.id)}" />
                    <c:set var="price" value="giaTri_${ts.id}" />
                    <c:set var="condition" value="tinhTrang_${ts.id}" />
                    <c:set var="note" value="ghiChu_${ts.id}" />
                    <tr data-asset>
                      <td>
                        <input type="checkbox" id="ts-${ts.id}" class="form-check-input" name="taiSanId" value="${ts.id}"
                               ${empty ts.lyDoKhongTheThanhLy ? (chosen ? 'checked' : '') : 'disabled'}>
                      </td>
                      <td>
                        <label for="ts-${ts.id}">
                          <strong><c:out value="${ts.maTaiSan}" /></strong> · <c:out value="${ts.tenTaiSan}" />
                          <span class="d-block small text-muted"><c:out value="${ts.serial}" /></span>
                        </label>
                      </td>
                      <c:choose>
                        <c:when test="${not empty ts.lyDoKhongTheThanhLy}">
                          <td colspan="3" class="small text-muted">
                            <c:if test="${chosen}"><span class="text-danger">Sẽ loại khỏi phiếu khi lưu.</span></c:if>
                            <c:out value="${ts.lyDoKhongTheThanhLy}" />
                          </td>
                        </c:when>
                        <c:otherwise>
                          <td>
                            <input type="text" class="form-control" name="${condition}" aria-label="Tình trạng tài sản #${ts.id}" maxlength="100"
                                   value="<c:out value='${not empty error && chosen ? param[condition] : (not empty d.tinhTrang ? d.tinhTrang : conditions[ts.tinhTrang])}' default='${ts.tinhTrang}' />">
                          </td>
                          <td>
                            <input type="number" class="form-control" name="${price}" aria-label="Giá trị thanh lý tài sản #${ts.id}"
                                   min="0" max="9999999999999.99" step="0.01"
                                   value="<c:out value='${not empty error && chosen ? param[price] : d.giaTri}' default='0' />">
                          </td>
                          <td>
                            <input type="text" class="form-control" name="${note}" aria-label="Ghi chú tài sản #${ts.id}" maxlength="4000"
                                   value="<c:out value='${not empty error && chosen ? param[note] : d.ghiChu}' />">
                          </td>
                        </c:otherwise>
                      </c:choose>
                    </tr>
                  </c:forEach>
                  <tr id="no-assets" ${empty assets ? '' : 'hidden'}><td colspan="5" class="text-center text-muted py-4">Không tìm thấy tài sản nào.</td></tr>
                </tbody>
              </table>
            </div>
          </div>
          <div class="col-12 d-flex flex-wrap gap-2 mt-4">
            <button type="submit" class="btn btn-primary" ${eligible == 0 ? 'disabled' : ''}>${editing ? 'Cập nhật' : 'Lưu phiếu thanh lý'}</button>
            <a href="${url}" class="btn btn-outline-secondary">Quay lại</a>
          </div>
        </form>
      </div>
    </div>
  </section>
  <script src="${pageContext.request.contextPath}/assets/js/thanhly.js"></script>
</main>
<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />
