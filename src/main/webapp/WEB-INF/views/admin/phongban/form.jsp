<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<c:url var="departmentUrl" value="/admin/phongban" />
<jsp:include page="/WEB-INF/views/admin/home/header.jsp" />
<jsp:include page="/WEB-INF/views/admin/home/sidebar.jsp" />

<main id="main" class="main">
  <div class="pagetitle">
    <h2>${editing ? 'Chỉnh sửa phòng ban' : 'Thêm phòng ban mới'}</h2>
    <nav aria-label="Đường dẫn">
      <ol class="breadcrumb">
        <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/admin/home">Trang chủ</a></li>
        <li class="breadcrumb-item"><a href="${departmentUrl}">Phòng ban</a></li>
        <li class="breadcrumb-item active" aria-current="page">${editing ? 'Chỉnh sửa' : 'Thêm mới'}</li>
      </ol>
    </nav>
  </div>

  <section class="section">
    <div class="card col-xl-9">
      <div class="card-body pt-4">
        <c:if test="${not empty error}">
          <div class="alert alert-danger" role="alert"><c:out value="${error}" /></div>
        </c:if>
        <p class="text-muted">Các trường có dấu <span class="text-danger">*</span> là bắt buộc.</p>

        <form action="${departmentUrl}" method="post" class="row g-3">
          <input type="hidden" name="action" value="${editing ? 'edit' : 'create'}">
          <input type="hidden" name="pbId" value="${pb.pbId}">
          <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.phongBanCsrfToken}' />">

          <div class="col-md-6">
            <label for="maPhongBan" class="form-label">Mã phòng ban <span class="text-danger">*</span></label>
            <input type="text" id="maPhongBan" name="maPhongBan" class="form-control" maxlength="30"
                   value="<c:out value='${pb.maPhongBan}' />" placeholder="Ví dụ: PB006" required>
          </div>
          <div class="col-md-6">
            <label for="tenPhongBan" class="form-label">Tên phòng ban <span class="text-danger">*</span></label>
            <input type="text" id="tenPhongBan" name="tenPhongBan" class="form-control" maxlength="150"
                   value="<c:out value='${pb.tenPhongBan}' />" required>
          </div>
          <div class="col-12">
            <label for="diaChi" class="form-label">Địa chỉ</label>
            <input type="text" id="diaChi" name="diaChi" class="form-control" maxlength="255"
                   value="<c:out value='${pb.diaChi}' />" placeholder="Tầng, tòa nhà hoặc địa chỉ phòng ban">
          </div>
          <div class="col-md-6">
            <label for="soDienThoai" class="form-label">Số điện thoại</label>
            <input type="tel" id="soDienThoai" name="soDienThoai" class="form-control" maxlength="15"
                   value="<c:out value='${pb.soDienThoai}' />" aria-describedby="phoneHint">
            <div id="phoneHint" class="form-text">Để trống hoặc nhập ít nhất 6 chữ số, tối đa 15 ký tự.</div>
          </div>
          <div class="col-md-6">
            <label for="nguoiPhuTrach" class="form-label">Người phụ trách</label>
            <input type="text" id="nguoiPhuTrach" name="nguoiPhuTrach" class="form-control" maxlength="100"
                   value="<c:out value='${pb.nguoiPhuTrach}' />">
          </div>
          <div class="col-md-6">
            <label for="trangThai" class="form-label">Trạng thái <span class="text-danger">*</span></label>
            <select id="trangThai" name="trangThai" class="form-select" required>
              <option value="true" ${pb.trangThai ? 'selected' : ''}>Hoạt động</option>
              <option value="false" ${pb.trangThai ? '' : 'selected'}>Ngừng hoạt động</option>
            </select>
          </div>
          <div class="col-12 mt-4 d-flex gap-2">
            <button type="submit" class="btn btn-primary"><i class="bi bi-save" aria-hidden="true"></i> ${editing ? 'Cập nhật' : 'Lưu phòng ban'}</button>
            <a href="${departmentUrl}" class="btn btn-secondary">Quay lại</a>
          </div>
        </form>
      </div>
    </div>
  </section>
</main>

<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />
