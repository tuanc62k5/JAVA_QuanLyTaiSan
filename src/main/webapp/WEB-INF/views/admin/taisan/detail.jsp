<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="title" value="Chi tiết tài sản" />
<%@ include file="top.jspf" %>
  <section class="section">
    <div class="card col-xl-9">
      <div class="card-body">
        <h5 class="card-title text-break"><c:out value="${ts.maTaiSan}" /> · <c:out value="${ts.tenTaiSan}" /></h5>
        <dl class="row g-2 text-break">
          <dt class="col-sm-4">Danh mục</dt><dd class="col-sm-8"><c:out value="${ts.tenDanhMuc}" /></dd>
          <dt class="col-sm-4">Số serial</dt><dd class="col-sm-8"><c:out value="${ts.serial}" default="—" /></dd>
          <dt class="col-sm-4">Vị trí</dt><dd class="col-sm-8"><c:out value="${ts.viTri}" default="—" /></dd>
          <dt class="col-sm-4">Ngày mua</dt><dd class="col-sm-8">${empty ts.ngayMua ? '—' : ''}<fmt:formatDate value="${ts.ngayMua}" pattern="dd/MM/yyyy" /></dd>
          <dt class="col-sm-4">Nguyên giá</dt><dd class="col-sm-8"><fmt:formatNumber value="${ts.nguyenGia}" maxFractionDigits="2" /> đ</dd>
          <dt class="col-sm-4">Hạn bảo hành</dt><dd class="col-sm-8">${empty ts.hanBaoHanh ? '—' : ''}<fmt:formatDate value="${ts.hanBaoHanh}" pattern="dd/MM/yyyy" /></dd>
          <dt class="col-sm-4">Tình trạng</dt><dd class="col-sm-8"><c:out value="${conditions[ts.tinhTrang]}" default="${ts.tinhTrang}" /></dd>
          <dt class="col-sm-4">Trạng thái</dt><dd class="col-sm-8"><c:out value="${states[ts.trangThai]}" default="${ts.trangThai}" /> · ${ts.dangQuanLy ? 'Đang quản lý' : 'Ngừng quản lý'}</dd>
          <dt class="col-sm-4">Mô tả</dt><dd class="col-sm-8"><c:out value="${ts.moTa}" default="—" /></dd>
          <dt class="col-sm-4">Ghi chú</dt><dd class="col-sm-8"><c:out value="${ts.ghiChu}" default="—" /></dd>
          <dt class="col-sm-4">Ngày tạo</dt><dd class="col-sm-8"><fmt:formatDate value="${ts.ngayTao}" pattern="dd/MM/yyyy" /></dd>
        </dl>
        <div class="d-flex flex-wrap gap-2 mt-4">
          <c:if test="${!ts.daThanhLy}"><a href="${url}?action=edit&amp;id=${ts.id}" class="btn btn-primary">Sửa tài sản</a></c:if>
          <c:if test="${empty ts.lyDoKhongTheThanhLy}">
            <a href="${pageContext.request.contextPath}/admin/thanhly?action=create&amp;taiSanId=${ts.id}" class="btn btn-outline-primary">Lập phiếu thanh lý</a>
          </c:if>
          <a href="${url}" class="btn btn-outline-secondary">Quay lại</a>
        </div>
      </div>
    </div>
  </section>
</main>
<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />
