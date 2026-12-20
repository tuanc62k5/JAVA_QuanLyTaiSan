<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="title" value="Quản lý tài sản" />
<%@ include file="top.jspf" %>
  <section class="section">
    <div class="card">
      <div class="card-body">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-3">
          <h5 class="card-title mb-0">Danh sách tài sản</h5>
          <a href="${url}?action=create" class="btn btn-primary"><i class="bi bi-plus-circle" aria-hidden="true"></i> Thêm tài sản</a>
        </div>
        <form method="get" action="${url}" class="row g-3 align-items-end mb-4">
          <div class="col-xl-3 col-md-6">
            <label for="keyword" class="form-label">Tìm tài sản</label>
            <input type="search" id="keyword" name="keyword" class="form-control" maxlength="150"
                   value="<c:out value='${param.keyword}' />" placeholder="Mã, tên, serial hoặc vị trí">
          </div>
          <div class="col-xl-3 col-md-6">
            <label for="danhMucId" class="form-label">Danh mục</label>
            <select id="danhMucId" name="danhMucId" class="form-select">
              <option value="">Tất cả danh mục</option>
              <c:forEach var="dm" items="${categories}">
                <option value="${dm.dmtsId}" ${param.danhMucId == dm.dmtsId ? 'selected' : ''}><c:out value="${dm.tenDanhMuc}" /></option>
              </c:forEach>
            </select>
          </div>
          <div class="col-xl-3 col-md-6">
            <label for="trangThai" class="form-label">Trạng thái</label>
            <select id="trangThai" name="trangThai" class="form-select">
              <option value="">Tất cả trạng thái</option>
              <c:forEach var="s" items="${states}">
                <option value="${s.key}" ${param.trangThai == s.key ? 'selected' : ''}>${s.value}</option>
              </c:forEach>
            </select>
          </div>
          <div class="col-xl-3 col-md-6 d-flex flex-wrap gap-2">
            <button type="submit" class="btn btn-primary">Tìm kiếm</button>
            <a href="${url}" class="btn btn-outline-secondary">Đặt lại</a>
          </div>
        </form>
        <p><strong>${empty listTS ? 0 : listTS.size()}</strong> tài sản phù hợp</p>
        <div class="table-responsive">
          <table class="table table-hover align-middle">
            <thead><tr>
              <th scope="col">Mã tài sản</th><th scope="col">Tên tài sản</th><th scope="col">Danh mục</th>
              <th scope="col">Ngày mua</th><th scope="col" class="text-end">Nguyên giá (đ)</th>
              <th scope="col">Tình trạng</th><th scope="col">Trạng thái</th><th scope="col">Thao tác</th>
            </tr></thead>
            <tbody>
              <c:forEach var="ts" items="${listTS}">
                <tr>
                  <td><a class="fw-bold" href="${url}?action=detail&amp;id=${ts.id}"><c:out value="${ts.maTaiSan}" /></a></td>
                  <td class="text-break"><c:out value="${ts.tenTaiSan}" /><div class="small text-muted"><c:out value="${ts.viTri}" /></div></td>
                  <td><c:out value="${ts.tenDanhMuc}" /></td>
                  <td class="text-nowrap"><fmt:formatDate value="${ts.ngayMua}" pattern="dd/MM/yyyy" /></td>
                  <td class="text-end"><fmt:formatNumber value="${ts.nguyenGia}" maxFractionDigits="2" /></td>
                  <td><c:out value="${conditions[ts.tinhTrang]}" default="${ts.tinhTrang}" /></td>
                  <td>
                    <span class="badge ${ts.daThanhLy ? 'bg-secondary' : ts.trangThai == 'DaCapPhat' ? 'bg-primary' : 'bg-success'}">
                      <c:out value="${states[ts.trangThai]}" default="${ts.trangThai}" />
                    </span>
                    <c:if test="${!ts.dangQuanLy && !ts.daThanhLy}"><div class="small text-muted">Ngừng quản lý</div></c:if>
                  </td>
                  <td class="text-nowrap">
                    <a href="${url}?action=detail&amp;id=${ts.id}" class="btn btn-outline-primary btn-sm">Chi tiết</a>
                    <c:if test="${!ts.daThanhLy}">
                      <a href="${url}?action=edit&amp;id=${ts.id}" class="btn btn-outline-secondary btn-sm">Sửa</a>
                      <c:if test="${ts.trangThai == 'ChuaCapPhat'}">
                        <form action="${url}" method="post" class="d-inline" onsubmit="return confirm('Bạn có chắc chắn muốn xóa tài sản này không?');">
                          <input type="hidden" name="csrfToken" value="${sessionScope.taiSanCsrfToken}">
                          <input type="hidden" name="action" value="delete">
                          <input type="hidden" name="id" value="${ts.id}">
                          <input type="hidden" name="version" value="${ts.version}">
                          <button type="submit" class="btn btn-outline-danger btn-sm">Xóa</button>
                        </form>
                      </c:if>
                    </c:if>
                  </td>
                </tr>
              </c:forEach>
              <c:if test="${empty listTS}">
                <tr><td colspan="8" class="text-center text-muted py-4">Không tìm thấy tài sản nào.</td></tr>
              </c:if>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </section>
</main>
<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />
