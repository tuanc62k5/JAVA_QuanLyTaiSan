<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<jsp:include page="/admin/home/header.jsp" />
<jsp:include page="/admin/home/sidebar.jsp" />

<main id="main" class="main">
  <div class="pagetitle">
    <h2>Chỉnh sửa tài khoản</h2>
  </div>

  <section class="section">
    <div class="card col-lg-8">
      <div class="card-body pt-4">

        <c:if test="${not empty error}">
          <div class="alert alert-danger">${error}</div>
        </c:if>

        <form action="${pageContext.request.contextPath}/admin/taikhoan" method="post" class="row g-3">
          <input type="hidden" name="action" value="edit">
          <input type="hidden" name="tkId" value="${tk.tkId}">

          <div class="col-md-6">
            <label class="form-label">Tên đăng nhập <span class="text-danger">*</span></label>
            <input type="text" name="tenDangNhap" class="form-control" value="${tk.tenDangNhap}" required>
          </div>

          <div class="col-md-6">
            <label class="form-label">Mật khẩu mới</label>
            <input type="password" name="matKhau" class="form-control" placeholder="Để trống nếu không đổi mật khẩu">
          </div>

          <div class="col-md-6">
            <label class="form-label">Họ và tên <span class="text-danger">*</span></label>
            <input type="text" name="hoTen" class="form-control" value="${tk.hoTen}" required>
          </div>

          <div class="col-md-6">
            <label class="form-label">Email</label>
            <input type="email" name="email" class="form-control" value="${tk.email}">
          </div>

          <div class="col-md-6">
            <label class="form-label">Số điện thoại</label>
            <input type="text" name="soDienThoai" class="form-control" value="${tk.soDienThoai}">
          </div>

          <div class="col-md-6">
            <label class="form-label">Phòng ban</label>
            <select name="pbId" class="form-select">
              <option value="">-- Không thuộc phòng ban --</option>
              <c:forEach var="pb" items="${departments}">
                <option value="${pb.pbId}" ${tk.pbId == pb.pbId ? 'selected' : ''}>
                  ${pb.tenPhongBan}${pb.trangThai ? '' : ' (ngừng hoạt động)'}
                </option>
              </c:forEach>
            </select>
          </div>

          <div class="col-md-6">
            <label class="form-label">Vai trò</label>
            <select name="vaiTro" class="form-select">
              <option value="Admin" ${tk.vaiTro == 'Admin' ? 'selected' : ''}>Quản trị viên</option>
              <option value="NhanVien" ${tk.vaiTro == 'NhanVien' ? 'selected' : ''}>Nhân viên</option>
            </select>
          </div>

          <div class="col-md-6">
            <label class="form-label">Trạng thái</label>
            <select name="trangThai" class="form-select">
              <option value="true" ${tk.trangThai == 1 ? 'selected' : ''}>Hoạt động</option>
              <option value="false" ${tk.trangThai == 0 ? 'selected' : ''}>Bị khóa</option>
            </select>
          </div>

          <div class="col-12 mt-4">
            <button type="submit" class="btn btn-primary"><i class="bi bi-save"></i> Cập nhật</button>
            <a href="${pageContext.request.contextPath}/admin/taikhoan" class="btn btn-secondary">Quay lại</a>
          </div>
        </form>
      </div>
    </div>
  </section>
</main>

<jsp:include page="/admin/home/footer.jsp" />