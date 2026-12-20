<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="title" value="Chi tiết phiếu thanh lý" />
<%@ include file="top.jspf" %>
  <section class="section">
    <div class="card">
      <div class="card-body">
        <div class="d-flex align-items-center flex-wrap gap-3">
          <h5 class="card-title">Phiếu <c:out value="${p.maPhieu}" /></h5>
          <%@ include file="status.jspf" %>
        </div>
        <dl class="row g-2 text-break">
          <dt class="col-md-3">Ngày thanh lý</dt><dd class="col-md-9"><fmt:formatDate value="${p.ngayThanhLy}" pattern="dd/MM/yyyy" /></dd>
          <dt class="col-md-3">Người lập</dt><dd class="col-md-9"><c:out value="${p.nguoiLap}" /></dd>
          <dt class="col-md-3">Phương thức</dt><dd class="col-md-9"><c:out value="${p.phuongThuc}" default="—" /></dd>
          <dt class="col-md-3">Lý do</dt><dd class="col-md-9"><c:out value="${p.lyDo}" /></dd>
          <dt class="col-md-3">Ghi chú</dt><dd class="col-md-9"><c:out value="${p.ghiChu}" default="—" /></dd>
        </dl>
        <div class="table-responsive">
          <table class="table table-hover align-middle">
            <thead class="text-nowrap"><tr>
              <th scope="col">Mã tài sản</th><th scope="col">Tên tài sản</th><th scope="col">Tình trạng</th>
              <th scope="col">Ghi chú</th><th scope="col" class="text-end">Giá trị thanh lý (đ)</th>
            </tr></thead>
            <tbody>
              <c:forEach var="item" items="${p.chiTiet}">
                <tr>
                  <td><a href="${pageContext.request.contextPath}/admin/taisan?action=detail&amp;id=${item.key}"><c:out value="${item.value.maTaiSan}" /></a></td>
                  <td><c:out value="${item.value.tenTaiSan}" /></td>
                  <td class="text-break"><c:out value="${item.value.tinhTrang}" default="—" /></td>
                  <td class="text-break"><c:out value="${item.value.ghiChu}" default="—" /></td>
                  <td class="text-end"><fmt:formatNumber value="${item.value.giaTri}" maxFractionDigits="2" /></td>
                </tr>
              </c:forEach>
            </tbody>
            <tfoot><tr class="fw-bold">
              <td colspan="4">Tổng giá trị (${p.soTaiSan} tài sản)</td>
              <td class="text-end"><fmt:formatNumber value="${p.tongGiaTri}" maxFractionDigits="2" /> đ</td>
            </tr></tfoot>
          </table>
        </div>
        <c:if test="${p.choDuyet}">
          <p class="text-muted">Khi duyệt phiếu, tất cả tài sản trong phiếu sẽ chuyển sang trạng thái đã thanh lý và ngừng quản lý.</p>
        </c:if>
        <div class="d-flex flex-wrap gap-2 mt-4">
          <c:if test="${p.choDuyet}">
            <form action="${url}" method="post" class="d-flex flex-wrap gap-2">
              <input type="hidden" name="csrfToken" value="${sessionScope.thanhLyCsrfToken}">
              <input type="hidden" name="id" value="${p.id}">
              <input type="hidden" name="version" value="${p.version}">
              <button name="action" value="approve" type="submit" class="btn btn-primary"
                      onclick="return confirm('Duyệt thanh lý toàn bộ tài sản trong phiếu này? Thao tác này không thể hoàn tác.');">Duyệt phiếu</button>
              <a href="${url}?action=edit&amp;id=${p.id}" class="btn btn-outline-secondary">Sửa phiếu</a>
              <button name="action" value="cancel" type="submit" class="btn btn-outline-danger"
                      onclick="return confirm('Bạn có chắc chắn muốn hủy phiếu thanh lý này không?');">Hủy phiếu</button>
            </form>
          </c:if>
          <a href="${url}" class="btn btn-outline-secondary">Quay lại</a>
        </div>
      </div>
    </div>
  </section>
</main>
<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />
