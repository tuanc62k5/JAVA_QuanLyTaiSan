<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:url var="categoryUrl" value="/admin/danhmuc" />
<c:set var="editing" value="${dm.dmtsId > 0}" />
<jsp:include page="/WEB-INF/views/admin/home/header.jsp" />
<jsp:include page="/WEB-INF/views/admin/home/sidebar.jsp" />

<main id="main" class="main">
  <div class="pagetitle">
    <h1>${editing ? 'Sửa danh mục tài sản' : 'Thêm danh mục tài sản'}</h1>
    <nav aria-label="Đường dẫn">
      <ol class="breadcrumb">
        <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/admin/home">Trang chủ</a></li>
        <li class="breadcrumb-item"><a href="${categoryUrl}">Danh mục tài sản</a></li>
        <li class="breadcrumb-item active">${editing ? 'Sửa' : 'Thêm mới'}</li>
      </ol>
    </nav>
  </div>
  <section class="section">
    <div class="card col-xl-9">
      <div class="card-body pt-4">
        <h5 class="card-title pt-0">Thông tin danh mục</h5>
        <c:if test="${not empty error}">
          <div class="alert alert-danger" role="alert"><c:out value="${error}" /></div>
        </c:if>
        <form action="${categoryUrl}" method="post" class="row g-3">
          <input type="hidden" name="action" value="${editing ? 'edit' : 'create'}">
          <input type="hidden" name="dmtsId" value="${dm.dmtsId}">
          <input type="hidden" name="version" value="${dm.version}">
          <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.danhMucCsrfToken}' />">
          <div class="col-md-6">
            <label for="maDanhMuc" class="form-label">Mã danh mục <span class="text-danger">*</span></label>
            <input type="text" id="maDanhMuc" name="maDanhMuc" class="form-control" maxlength="30" required
                   value="<c:out value='${dm.maDanhMuc}' />" placeholder="Ví dụ: DM006">
          </div>
          <div class="col-md-6">
            <label for="tenDanhMuc" class="form-label">Tên danh mục <span class="text-danger">*</span></label>
            <input type="text" id="tenDanhMuc" name="tenDanhMuc" class="form-control" maxlength="100" required
                   value="<c:out value='${dm.tenDanhMuc}' />">
          </div>
          <div class="col-12">
            <label for="moTa" class="form-label">Mô tả</label>
            <textarea id="moTa" name="moTa" class="form-control" rows="4" maxlength="65535"><c:out value="${dm.moTa}" /></textarea>
          </div>
          <div class="col-md-6">
            <label for="trangThai" class="form-label">Trạng thái <span class="text-danger">*</span></label>
            <select id="trangThai" name="trangThai" class="form-select" required>
              <option value="true" ${dm.trangThai ? 'selected' : ''}>Hoạt động</option>
              <option value="false" ${dm.trangThai ? '' : 'selected'}>Ngừng hoạt động</option>
            </select>
          </div>
          <div class="col-12 d-flex gap-2 mt-4">
            <button type="submit" class="btn btn-primary">${editing ? 'Cập nhật' : 'Lưu danh mục'}</button>
            <a href="${categoryUrl}" class="btn btn-outline-secondary">Quay lại</a>
          </div>
        </form>
      </div>
    </div>
  </section>
</main>
<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />
