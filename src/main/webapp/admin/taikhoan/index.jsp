<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<jsp:include page="/admin/home/header.jsp" />
<jsp:include page="/admin/home/sidebar.jsp" />

<main id="main" class="main">
  <div class="pagetitle">
    <h2>Quản lý tài khoản</h2>
  </div>

  <div class="mb-3">
    <a href="${pageContext.request.contextPath}/admin/taikhoan?action=create" class="btn btn-success">
      <i class="bi bi-plus-circle"></i> Thêm tài khoản
    </a>
  </div>

  <form method="get" action="${pageContext.request.contextPath}/admin/taikhoan"
        class="d-flex justify-content-between align-items-center mb-3">
    <div class="d-flex gap-3">
      <select name="vaiTro" class="form-select" style="width: 180px;">
		<option value="">-- Tất cả vai trò --</option>
		<option value="Admin" ${vaiTro == 'Admin' ? 'selected' : ''}>Quản trị viên</option>
		<option value="NhanVien" ${vaiTro == 'NhanVien' ? 'selected' : ''}>Nhân viên</option>
	</select>

      <select name="trangThai" class="form-select" style="width: 160px;">
        <option value="">-- Trạng thái --</option>
        <option value="true" ${trangThai == 'true' ? 'selected' : ''}>Hoạt động</option>
        <option value="false" ${trangThai == 'false' ? 'selected' : ''}>Bị khóa</option>
      </select>

      <button type="submit" class="btn btn-primary">
        <i class="bi bi-funnel"></i> Lọc
      </button>
    </div>

    <div>
      <input type="text" name="keyword" value="${keyword}" class="form-control"
             placeholder="Tìm tên, tài khoản, email..." style="width: 260px;" />
    </div>
  </form>

  <section class="section">
    <div class="card">
      <div class="card-body pt-4">
        <div class="table-responsive">
          <table class="table table-bordered table-hover align-middle text-center">
            <thead class="table-light">
              <tr>
                <th>#</th>
                <th>Tên đăng nhập</th>
                <th>Họ và tên</th>
                <th>Số điện thoại</th>
                <th>Email</th>
                <th>Vai trò</th>
                <th>Trạng thái</th>
                <th>Chức năng</th>
              </tr>
            </thead>
            <tbody>
              <c:choose>
                <c:when test="${not empty listTaiKhoan}">
                  <c:forEach var="item" items="${listTaiKhoan}">
                    <tr>
                      <td>${item.tkId}</td>
                      <td class="fw-bold">${item.tenDangNhap}</td>
                      <td>${item.hoTen}</td>
                      <td>${item.soDienThoai}</td>
                      <td>${item.email}</td>
                      <td>
						<c:choose>
							<c:when test="${item.vaiTro == 'Admin'}">
								<span class="badge bg-primary">Quản trị viên</span>
							</c:when>
							<c:otherwise>
								<span class="badge bg-info text-dark">Nhân viên</span>
							</c:otherwise>
						</c:choose>
						</td>
                      <td>
                        <c:choose>
                          <c:when test="${item.trangThai == 1}">
                            <span class="badge bg-success">Hoạt động</span>
                          </c:when>
                          <c:otherwise>
                            <span class="badge bg-danger">Bị khóa</span>
                          </c:otherwise>
                        </c:choose>
                      </td>
                      <td>
                        <a href="${pageContext.request.contextPath}/admin/taikhoan?action=edit&id=${item.tkId}"
                           class="btn btn-primary btn-sm" title="Sửa tài khoản">
                          <i class="bi bi-pencil"></i>
                        </a>
                        <form action="${pageContext.request.contextPath}/admin/taikhoan" method="post"
                              class="d-inline"
                              onsubmit="return confirm('Bạn có chắc chắn muốn xóa tài khoản ${item.tenDangNhap} không?');">
                          <input type="hidden" name="action" value="delete" />
                          <input type="hidden" name="tkId" value="${item.tkId}" />
                          <button type="submit" class="btn btn-danger btn-sm" title="Xóa tài khoản">
                            <i class="bi bi-trash"></i>
                          </button>
                        </form>
                      </td>
                    </tr>
                  </c:forEach>
                </c:when>
                <c:otherwise>
                  <tr>
                    <td colspan="8" class="text-center text-muted">Không tìm thấy tài khoản nào.</td>
                  </tr>
                </c:otherwise>
              </c:choose>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </section>
</main>

<jsp:include page="/admin/home/footer.jsp" />