<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="title" value="Quản lý thanh lý tài sản" />
<%@ include file="top.jspf" %>
  <section class="section">
    <div class="card">
      <div class="card-body">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-3">
          <h5 class="card-title mb-0">Danh sách phiếu thanh lý</h5>
          <a href="${url}?action=create" class="btn btn-primary"><i class="bi bi-plus-circle" aria-hidden="true"></i> Lập phiếu thanh lý</a>
        </div>
        <form method="get" action="${url}" class="row g-3 align-items-end mb-4">
          <div class="col-lg-5 col-md-6">
            <label for="keyword" class="form-label">Tìm phiếu thanh lý</label>
            <input type="search" name="keyword" id="keyword" class="form-control" maxlength="150"
                   value="<c:out value='${param.keyword}' />" placeholder="Mã phiếu, người lập, mã hoặc tên tài sản">
          </div>
          <div class="col-lg-3 col-md-6">
            <label for="trangThai" class="form-label">Trạng thái</label>
            <select id="trangThai" name="trangThai" class="form-select">
              <option value="">Tất cả trạng thái</option>
              <c:forEach var="s" items="${states}">
                <option value="${s.key}" ${param.trangThai == s.key ? 'selected' : ''}>${s.value}</option>
              </c:forEach>
            </select>
          </div>
          <div class="col-lg-4 d-flex gap-2">
            <button class="btn btn-primary" type="submit">Tìm kiếm</button>
            <a class="btn btn-outline-secondary" href="${url}">Đặt lại</a>
          </div>
        </form>
        <p><strong>${empty receipts ? 0 : receipts.size()}</strong> phiếu phù hợp</p>
        <div class="table-responsive">
          <table class="table table-hover align-middle">
            <thead><tr>
              <th scope="col">Mã phiếu</th><th scope="col">Ngày thanh lý</th><th scope="col">Người lập</th>
              <th scope="col">Phương thức</th><th scope="col" class="text-center">Số tài sản</th>
              <th scope="col" class="text-end">Tổng giá trị (đ)</th><th scope="col">Trạng thái</th><th scope="col">Thao tác</th>
            </tr></thead>
            <tbody>
              <c:forEach var="p" items="${receipts}">
                <tr>
                  <td><a class="fw-bold" href="${url}?action=detail&amp;id=${p.id}"><c:out value="${p.maPhieu}" /></a></td>
                  <td class="text-nowrap"><fmt:formatDate value="${p.ngayThanhLy}" pattern="dd/MM/yyyy" /></td>
                  <td><c:out value="${p.nguoiLap}" /></td>
                  <td class="text-break"><c:out value="${p.phuongThuc}" default="—" /></td>
                  <td class="text-center">${p.soTaiSan}</td>
                  <td class="text-end"><fmt:formatNumber value="${p.tongGiaTri}" maxFractionDigits="2" /></td>
                  <td><%@ include file="status.jspf" %></td>
                  <td class="text-nowrap">
                    <a href="${url}?action=detail&amp;id=${p.id}" class="btn btn-outline-primary btn-sm">Chi tiết</a>
                    <c:if test="${p.choDuyet}">
                      <a href="${url}?action=edit&amp;id=${p.id}" class="btn btn-outline-secondary btn-sm">Sửa</a>
                    </c:if>
                  </td>
                </tr>
              </c:forEach>
              <c:if test="${empty receipts}">
                <tr><td colspan="8" class="text-center text-muted py-4">Không tìm thấy phiếu thanh lý nào.</td></tr>
              </c:if>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </section>
</main>
<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />
