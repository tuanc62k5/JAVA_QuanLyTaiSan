<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="editing" value="${ts.id > 0}" />
<c:set var="title" value="${editing ? 'Sửa tài sản' : 'Thêm tài sản'}" />
<c:set var="f" value="${empty error ? ts : param}" />
<%@ include file="top.jspf" %>
  <section class="section">
    <div class="card col-xl-9">
      <div class="card-body pt-4">
        <h5 class="card-title pt-0">Thông tin tài sản</h5>
        <form method="post" action="${url}" class="row g-3">
          <input type="hidden" name="action" value="${editing ? 'edit' : 'create'}">
          <input type="hidden" name="id" value="${ts.id}">
          <input type="hidden" name="version" value="<c:out value='${f.version}' />">
          <input type="hidden" name="csrfToken" value="${sessionScope.taiSanCsrfToken}">
          <div class="col-md-6">
            <label for="maTaiSan" class="form-label">Mã tài sản <span class="text-danger">*</span></label>
            <input type="text" id="maTaiSan" name="maTaiSan" class="form-control" maxlength="30" required placeholder="Ví dụ: TS006"
                   value="<c:out value='${f.maTaiSan}' />">
          </div>
          <div class="col-md-6">
            <label for="tenTaiSan" class="form-label">Tên tài sản <span class="text-danger">*</span></label>
            <input type="text" id="tenTaiSan" name="tenTaiSan" class="form-control" maxlength="150" required
                   value="<c:out value='${f.tenTaiSan}' />">
          </div>
          <div class="col-md-6">
            <label for="danhMucId" class="form-label">Danh mục <span class="text-danger">*</span></label>
            <select id="danhMucId" name="danhMucId" class="form-select" required>
              <option value="">Chọn danh mục</option>
              <c:forEach var="dm" items="${categories}">
                <c:if test="${dm.trangThai || dm.dmtsId == ts.danhMucId}">
                  <option value="${dm.dmtsId}" ${f.danhMucId == dm.dmtsId.toString() ? 'selected' : ''}>
                    <c:out value="${dm.tenDanhMuc}" />${dm.trangThai ? '' : ' (ngừng hoạt động)'}
                  </option>
                </c:if>
              </c:forEach>
            </select>
          </div>
          <div class="col-md-6">
            <label for="serial" class="form-label">Số serial</label>
            <input type="text" id="serial" name="serial" class="form-control" maxlength="100"
                   value="<c:out value='${f.serial}' />">
          </div>
          <div class="col-md-6">
            <label for="ngayMua" class="form-label">Ngày mua</label>
            <input type="date" id="ngayMua" name="ngayMua" class="form-control" min="1000-01-01" max="9999-12-31"
                   value="<c:out value='${f.ngayMua}' />">
          </div>
          <div class="col-md-6">
            <label for="hanBaoHanh" class="form-label">Hạn bảo hành</label>
            <input type="date" id="hanBaoHanh" name="hanBaoHanh" class="form-control" min="1000-01-01" max="9999-12-31"
                   value="<c:out value='${f.hanBaoHanh}' />">
          </div>
          <div class="col-md-6">
            <label for="nguyenGia" class="form-label">Nguyên giá (đồng) <span class="text-danger">*</span></label>
            <input type="number" id="nguyenGia" name="nguyenGia" class="form-control" min="0" max="9999999999999.99" step="0.01" required
                   value="<c:out value='${f.nguyenGia}' />">
          </div>
          <div class="col-md-6">
            <label for="viTri" class="form-label">Vị trí</label>
            <input type="text" id="viTri" name="viTri" class="form-control" maxlength="150"
                   value="<c:out value='${f.viTri}' />">
          </div>
          <div class="col-md-6">
            <label for="tinhTrang" class="form-label">Tình trạng <span class="text-danger">*</span></label>
            <select id="tinhTrang" name="tinhTrang" class="form-select" required>
              <c:forEach var="s" items="${conditions}">
                <option value="${s.key}" ${f.tinhTrang == s.key ? 'selected' : ''}>${s.value}</option>
              </c:forEach>
            </select>
          </div>
          <div class="col-md-6">
            <label for="dangQuanLy" class="form-label">Quản lý <span class="text-danger">*</span></label>
            <select id="dangQuanLy" name="dangQuanLy" class="form-select" required>
              <option value="true" ${f.dangQuanLy == 'true' ? 'selected' : ''}>Đang quản lý</option>
              <option value="false" ${f.dangQuanLy == 'false' ? 'selected' : ''}>Ngừng quản lý</option>
            </select>
            <div class="form-text">Trạng thái sử dụng hiện tại: <c:out value="${states[ts.trangThai]}" default="${ts.trangThai}" /></div>
          </div>
          <div class="col-12">
            <label for="moTa" class="form-label">Mô tả</label>
            <textarea id="moTa" name="moTa" class="form-control" rows="3" maxlength="4000"><c:out value="${f.moTa}" /></textarea>
          </div>
          <div class="col-12">
            <label for="ghiChu" class="form-label">Ghi chú</label>
            <textarea id="ghiChu" name="ghiChu" class="form-control" rows="3" maxlength="4000"><c:out value="${f.ghiChu}" /></textarea>
          </div>
          <div class="col-12 d-flex gap-2 mt-4">
            <button type="submit" class="btn btn-primary">${editing ? 'Cập nhật' : 'Lưu tài sản'}</button>
            <a href="${url}" class="btn btn-outline-secondary">Quay lại</a>
          </div>
        </form>
      </div>
    </div>
  </section>
</main>
<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />
