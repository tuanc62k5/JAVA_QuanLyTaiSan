<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setLocale value="vi_VN" scope="page" />
<c:url var="categoryUrl" value="/admin/danhmuc" />
<jsp:include page="/WEB-INF/views/admin/home/header.jsp" />
<jsp:include page="/WEB-INF/views/admin/home/sidebar.jsp" />

<main id="main" class="main">
  <div class="pagetitle">
    <h1>Quản lý danh mục tài sản</h1>
    <nav aria-label="Đường dẫn">
      <ol class="breadcrumb">
        <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/admin/home">Trang chủ</a></li>
        <li class="breadcrumb-item active">Danh mục tài sản</li>
      </ol>
    </nav>
  </div>

  <c:if test="${not empty sessionScope.danhMucSuccessMsg}">
    <div class="alert alert-success" role="status"><c:out value="${sessionScope.danhMucSuccessMsg}" /></div>
    <c:remove var="danhMucSuccessMsg" scope="session" />
  </c:if>
  <c:if test="${not empty sessionScope.danhMucErrorMsg}">
    <div class="alert alert-danger" role="alert"><c:out value="${sessionScope.danhMucErrorMsg}" /></div>
    <c:remove var="danhMucErrorMsg" scope="session" />
  </c:if>
  <c:if test="${not empty error}">
    <div class="alert alert-danger" role="alert"><c:out value="${error}" /></div>
  </c:if>

  <section class="section">
    <div class="card">
      <div class="card-body">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-3">
          <h5 class="card-title mb-0">Danh sách danh mục tài sản</h5>
          <a href="${categoryUrl}?action=create" class="btn btn-primary">
            <i class="bi bi-plus-circle" aria-hidden="true"></i> Thêm danh mục
          </a>
        </div>

        <form method="get" action="${categoryUrl}" class="row g-3 align-items-end mb-4">
          <div class="col-lg-5 col-md-6">
            <label for="keyword" class="form-label">Mã hoặc tên danh mục</label>
            <input type="search" id="keyword" name="keyword" class="form-control" maxlength="100"
                   value="<c:out value='${keyword}' />" placeholder="Nhập từ khóa...">
          </div>
          <div class="col-lg-3 col-md-6">
            <label for="statusFilter" class="form-label">Trạng thái</label>
            <select id="statusFilter" name="trangThai" class="form-select">
              <option value="">Tất cả trạng thái</option>
              <option value="true" ${trangThai == 'true' ? 'selected' : ''}>Hoạt động</option>
              <option value="false" ${trangThai == 'false' ? 'selected' : ''}>Ngừng hoạt động</option>
            </select>
          </div>
          <div class="col-lg-4 d-flex gap-2">
            <button type="submit" class="btn btn-primary">Tìm kiếm</button>
            <a href="${categoryUrl}" class="btn btn-outline-secondary">Đặt lại</a>
          </div>
        </form>

        <p><strong>${listDanhMuc.size()}</strong> danh mục phù hợp</p>
        <div class="table-responsive">
          <table class="table table-hover align-middle" id="categories-table">
            <thead>
              <tr>
                <th scope="col">ID</th><th scope="col">Mã danh mục</th><th scope="col">Tên danh mục</th>
                <th scope="col">Mô tả</th><th scope="col">Ngày tạo</th>
                <th scope="col">Trạng thái</th><th scope="col">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              <c:forEach var="item" items="${listDanhMuc}">
                <tr data-category-id="${item.dmtsId}">
                  <td>${item.dmtsId}</td>
                  <td class="fw-bold"><c:out value="${item.maDanhMuc}" /></td>
                  <td><c:out value="${item.tenDanhMuc}" /></td>
                  <td class="text-break"><c:out value="${item.moTa}" /></td>
                  <td class="text-nowrap"><fmt:formatDate value="${item.ngayTao}" pattern="dd/MM/yyyy" /></td>
                  <td><span class="badge ${item.trangThai ? 'bg-success' : 'bg-secondary'}">${item.trangThai ? 'Hoạt động' : 'Ngừng hoạt động'}</span></td>
                  <td class="text-nowrap">
                    <a href="${categoryUrl}?action=edit&amp;id=${item.dmtsId}" class="btn btn-outline-secondary btn-sm">Sửa</a>
                    <form action="${categoryUrl}" method="post" class="d-inline"
                          onsubmit="return confirm('Bạn có chắc chắn muốn xóa danh mục này không?');">
                      <input type="hidden" name="action" value="delete">
                      <input type="hidden" name="dmtsId" value="${item.dmtsId}">
                      <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.danhMucCsrfToken}' />">
                      <button type="submit" class="btn btn-outline-danger btn-sm">Xóa</button>
                    </form>
                  </td>
                </tr>
              </c:forEach>
              <c:if test="${empty listDanhMuc}">
                <tr><td colspan="7" class="text-center text-muted py-4">Không tìm thấy danh mục nào.</td></tr>
              </c:if>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </section>
</main>
<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />
