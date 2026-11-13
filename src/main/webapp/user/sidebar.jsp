<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<aside class="sidebar">
    <div class="sidebar-brand">
        <div class="brand-icon">
            <i class="bi bi-building"></i>
        </div>
        <div class="brand-text">
            <h3>QL TÀI SẢN</h3>
            <span>Hệ thống quản lý tài sản</span>
        </div>
    </div>

    <div class="sidebar-user">
        <div class="user-avatar">
            <i class="bi bi-person-fill"></i>
        </div>
        <div class="user-info">
            <strong>
                <c:out value="${sessionScope.taiKhoan.hoTen}"
                       default="Nhân viên"/>
            </strong>
            <span>Nhân viên</span>
        </div>
    </div>

    <nav class="sidebar-menu">
        <div class="menu-heading">MENU CHÍNH</div>

        <a href="${pageContext.request.contextPath}/Home/Index"
           class="menu-item">
            <i class="bi bi-house-door"></i>
            <span>Trang chủ</span>
        </a>

        <a href="${pageContext.request.contextPath}/TaiSan/CuaToi"
           class="menu-item">
            <i class="bi bi-laptop"></i>
            <span>Tài sản của tôi</span>
        </a>

        <a href="${pageContext.request.contextPath}/YeuCau/Index"
           class="menu-item">
            <i class="bi bi-tools"></i>
            <span>Báo hỏng / Yêu cầu sửa chữa</span>
        </a>

        <a href="${pageContext.request.contextPath}/YeuCau/LichSu"
           class="menu-item">
            <i class="bi bi-clock-history"></i>
            <span>Lịch sử yêu cầu</span>
        </a>

        <a href="${pageContext.request.contextPath}/ThongBao/Index"
           class="menu-item">
            <i class="bi bi-bell"></i>
            <span>Thông báo</span>
        </a>

        <div class="menu-heading">CÁ NHÂN</div>

        <a href="${pageContext.request.contextPath}/TaiKhoan/HoSo"
           class="menu-item">
            <i class="bi bi-person-circle"></i>
            <span>Hồ sơ cá nhân</span>
        </a>
    </nav>

    <div class="sidebar-bottom">
        <a href="${pageContext.request.contextPath}/DangXuat"
           class="menu-item logout-item">
            <i class="bi bi-box-arrow-right"></i>
            <span>Đăng xuất</span>
        </a>
    </div>
</aside>