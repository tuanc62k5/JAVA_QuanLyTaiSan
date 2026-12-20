<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>

<c:url var="departmentUrl" value="/admin/phongban" />
<jsp:include page="/WEB-INF/views/admin/home/header.jsp" />
<jsp:include page="/WEB-INF/views/admin/home/sidebar.jsp" />

<main id="main" class="main">
  <div class="pagetitle">
    <h2>Quản lý phòng ban</h2>
    <nav aria-label="Đường dẫn">
      <ol class="breadcrumb">
        <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/admin/home">Trang chủ</a></li>
        <li class="breadcrumb-item active" aria-current="page">Phòng ban</li>
      </ol>
    </nav>
  </div>

  <c:if test="${not empty sessionScope.phongBanSuccessMsg}">
    <div class="alert alert-success" role="status"><c:out value="${sessionScope.phongBanSuccessMsg}" /></div>
    <c:remove var="phongBanSuccessMsg" scope="session" />
  </c:if>
  <c:if test="${not empty sessionScope.phongBanErrorMsg}">
    <div class="alert alert-danger" role="alert"><c:out value="${sessionScope.phongBanErrorMsg}" /></div>
    <c:remove var="phongBanErrorMsg" scope="session" />
  </c:if>

  <section class="section">
    <div class="card">
      <div class="card-body pt-4">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-4">
          <p class="mb-0 text-muted">Danh sách phòng ban trong hệ thống.</p>
          <a href="${departmentUrl}?action=create" class="btn btn-success">
            <i class="bi bi-plus-circle" aria-hidden="true"></i> Thêm phòng ban
          </a>
        </div>

        <form method="get" action="${departmentUrl}" class="row g-3 align-items-end mb-4">
          <div class="col-md-6">
            <label for="keyword" class="form-label">Tìm phòng ban</label>
            <input type="search" id="keyword" name="keyword" class="form-control"
                   value="<c:out value='${keyword}' />" placeholder="Nhập mã, tên phòng ban hoặc người phụ trách">
          </div>
          <div class="col-md-3">
            <label for="statusFilter" class="form-label">Trạng thái</label>
            <select id="statusFilter" name="trangThai" class="form-select">
              <option value="">Tất cả trạng thái</option>
              <option value="true" ${trangThai == 'true' ? 'selected' : ''}>Hoạt động</option>
              <option value="false" ${trangThai == 'false' ? 'selected' : ''}>Ngừng hoạt động</option>
            </select>
          </div>
          <div class="col-md-3 d-flex gap-2">
            <button type="submit" class="btn btn-primary"><i class="bi bi-search" aria-hidden="true"></i> Tìm kiếm</button>
            <a href="${departmentUrl}" class="btn btn-outline-secondary">Đặt lại</a>
          </div>
        </form>

        <div class="table-responsive">
          <table class="table table-bordered table-hover align-middle" id="departments-table">
            <caption>Danh sách phòng ban: ${listPhongBan.size()} kết quả.</caption>
            <thead class="table-light">
              <tr>
                <th scope="col">ID</th>
                <th scope="col">Mã phòng ban</th>
                <th scope="col">Tên phòng ban</th>
                <th scope="col">Địa chỉ</th>
                <th scope="col">Số điện thoại</th>
                <th scope="col">Người phụ trách</th>
                <th scope="col">Ngày tạo</th>
                <th scope="col">Trạng thái</th>
                <th scope="col">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              <c:forEach var="item" items="${listPhongBan}">
                <tr data-department-id="${item.pbId}">
                  <td>${item.pbId}</td>
                  <td class="fw-bold"><c:out value="${item.maPhongBan}" /></td>
                  <td><c:out value="${item.tenPhongBan}" /></td>
                  <td><c:out value="${item.diaChi}" default="—" /></td>
                  <td><c:out value="${item.soDienThoai}" default="—" /></td>
                  <td><c:out value="${item.nguoiPhuTrach}" default="—" /></td>
                  <td class="text-nowrap"><fmt:formatDate value="${item.ngayTao}" pattern="dd/MM/yyyy HH:mm" /></td>
                  <td>
                    <c:choose>
                      <c:when test="${item.trangThai}"><span class="badge bg-success">Hoạt động</span></c:when>
                      <c:otherwise><span class="badge bg-secondary">Ngừng hoạt động</span></c:otherwise>
                    </c:choose>
                  </td>
                  <td class="text-nowrap">
                    <a href="${departmentUrl}?action=edit&amp;id=${item.pbId}" class="btn btn-primary btn-sm" aria-label="Sửa phòng ban">
                      <i class="bi bi-pencil" aria-hidden="true"></i> Sửa
                    </a>
                    <form action="${departmentUrl}" method="post" class="d-inline"
                          onsubmit="return confirm('Bạn có chắc chắn muốn xóa phòng ban này không?');">
                      <input type="hidden" name="action" value="delete">
                      <input type="hidden" name="pbId" value="${item.pbId}">
                      <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.phongBanCsrfToken}' />">
                      <button type="submit" class="btn btn-danger btn-sm" aria-label="Xóa phòng ban">
                        <i class="bi bi-trash" aria-hidden="true"></i> Xóa
                      </button>
                    </form>
                  </td>
                </tr>
              </c:forEach>
              <c:if test="${empty listPhongBan}">
                <tr><td colspan="9" class="text-center text-muted py-4">Không tìm thấy phòng ban nào.</td></tr>
              </c:if>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </section>
</main>

<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />
