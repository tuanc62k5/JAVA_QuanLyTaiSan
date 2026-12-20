<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:if test="${empty formTaiKhoan}"><c:redirect url="/admin/taikhoan" /></c:if>
<%@ include file="/WEB-INF/views/admin/home/header.jsp" %>
<%@ include file="/WEB-INF/views/admin/home/sidebar.jsp" %>
<c:set var="editing" value="${formTaiKhoan.tkId > 0}" />
<c:set var="ownAccount" value="${editing && formTaiKhoan.tkId == sessionScope.account.tkId}" />

<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/taikhoan.css">
<main id="main" class="main account-page account-form-page">
    <div class="pagetitle">
        <h1>${editing ? 'Cập nhật tài khoản' : 'Thêm tài khoản'}</h1>
        <nav>
            <ol class="breadcrumb">
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/admin/home">Trang chủ</a></li>
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/admin/taikhoan">Quản lý tài khoản</a></li>
                <li class="breadcrumb-item active">${editing ? 'Cập nhật' : 'Thêm mới'}</li>
            </ol>
        </nav>
    </div>

    <section class="section">
        <div class="row">
            <div class="col-12">
                <div class="card">
                    <div class="card-body">
                        <h5 class="card-title">Thông tin tài khoản</h5>
                        <c:if test="${not empty errors}">
                            <div class="alert alert-danger" role="alert">
                                <ul class="mb-0">
                                    <c:forEach var="message" items="${errors}">
                                        <li><c:out value="${message}" /></li>
                                    </c:forEach>
                                </ul>
                            </div>
                        </c:if>

                        <form class="row g-3" method="post" action="${pageContext.request.contextPath}/admin/taikhoan">
                            <input type="hidden" name="action" value="${editing ? 'edit' : 'create'}">
                            <input type="hidden" name="tkId" value="${formTaiKhoan.tkId}">
                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.taiKhoanCsrfToken}' />">

                            <div class="col-md-6">
                                <label class="form-label" for="tenDangNhap">Tên đăng nhập <span class="text-danger">*</span></label>
                                <input class="form-control" type="text" id="tenDangNhap" name="tenDangNhap"
                                       maxlength="255" required autocomplete="off"
                                       value="<c:out value='${formTaiKhoan.tenDangNhap}' />">
                            </div>
                            <div class="col-md-6">
                                <label class="form-label" for="hoTen">Họ tên <span class="text-danger">*</span></label>
                                <input class="form-control" type="text" id="hoTen" name="hoTen" maxlength="255" required
                                       value="<c:out value='${formTaiKhoan.hoTen}' />">
                            </div>
                            <div class="col-md-6">
                                <label class="form-label" for="email">Email</label>
                                <input class="form-control" type="email" id="email" name="email" maxlength="255"
                                       value="<c:out value='${formTaiKhoan.email}' />">
                            </div>
                            <div class="col-md-6">
                                <label class="form-label" for="soDienThoai">Số điện thoại</label>
                                <input class="form-control" type="tel" id="soDienThoai" name="soDienThoai" maxlength="255"
                                       value="<c:out value='${formTaiKhoan.soDienThoai}' />">
                            </div>
                            <div class="col-md-6">
                                <label class="form-label" for="matKhau">${editing ? 'Mật khẩu mới' : 'Mật khẩu'}
                                    <c:if test="${not editing}"><span class="text-danger">*</span></c:if>
                                </label>
                                <input class="form-control" type="password" id="matKhau" name="matKhau"
                                       minlength="6" maxlength="255" autocomplete="new-password" ${editing ? '' : 'required'}>
                                <div class="form-text">${editing ? 'Để trống để giữ nguyên mật khẩu hiện tại.' : 'Mật khẩu có ít nhất 6 ký tự.'}</div>
                            </div>
                            <div class="col-md-6">
                                <label class="form-label" for="xacNhanMatKhau">Xác nhận mật khẩu
                                    <c:if test="${not editing}"><span class="text-danger">*</span></c:if>
                                </label>
                                <input class="form-control" type="password" id="xacNhanMatKhau" name="xacNhanMatKhau"
                                       maxlength="255" autocomplete="new-password" ${editing ? '' : 'required'}>
                            </div>
                            <div class="col-md-6">
                                <label class="form-label" for="vaiTro">Vai trò <span class="text-danger">*</span></label>
                                <select class="form-select" id="vaiTro" name="vaiTro" required ${ownAccount ? 'disabled' : ''}>
                                    <option value="Admin" ${formTaiKhoan.vaiTro == 'Admin' ? 'selected' : ''}>Quản trị viên</option>
                                    <option value="QuanLyTaiSan" ${formTaiKhoan.vaiTro == 'QuanLyTaiSan' ? 'selected' : ''}>Quản lý tài sản</option>
                                    <option value="NhanVien" ${formTaiKhoan.vaiTro == 'NhanVien' ? 'selected' : ''}>Nhân viên</option>
                                </select>
                            </div>
                            <div class="col-md-6">
                                <label class="form-label" for="trangThai">Trạng thái <span class="text-danger">*</span></label>
                                <select class="form-select" id="trangThai" name="trangThai" required ${ownAccount ? 'disabled' : ''}>
                                    <option value="1" ${formTaiKhoan.trangThai == 1 ? 'selected' : ''}>Đang hoạt động</option>
                                    <option value="0" ${formTaiKhoan.trangThai == 0 ? 'selected' : ''}>Đã khóa</option>
                                </select>
                            </div>
                            <c:if test="${ownAccount}">
                                <input type="hidden" name="vaiTro" value="Admin">
                                <input type="hidden" name="trangThai" value="1">
                                <div class="col-12">
                                    <div class="alert alert-info mb-0">Bạn không thể tự khóa hoặc thay đổi vai trò tài khoản đang đăng nhập.</div>
                                </div>
                            </c:if>
                            <div class="col-12">
                                <label class="form-label" for="pbId">Phòng ban</label>
                                <select class="form-select" id="pbId" name="pbId">
                                    <option value="">Chưa phân phòng ban</option>
                                    <c:forEach var="pb" items="${departments}">
                                        <option value="${pb.pbId}" ${formTaiKhoan.pbId == pb.pbId ? 'selected' : ''}>
                                            <c:out value="${pb.tenPhongBan}" />${pb.trangThai ? '' : ' (ngừng hoạt động)'}
                                        </option>
                                    </c:forEach>
                                </select>
                            </div>
                            <div class="col-12 account-form-actions">
                                <button class="btn btn-primary" type="submit"><i class="bi bi-save me-1"></i> Lưu tài khoản</button>
                                <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/admin/taikhoan">Hủy</a>
                            </div>
                        </form>
                    </div>
                </div>
            </div>
        </div>
    </section>
</main>

<%@ include file="/WEB-INF/views/admin/home/footer.jsp" %>
