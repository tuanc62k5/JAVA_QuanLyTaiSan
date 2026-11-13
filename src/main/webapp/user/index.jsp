<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Trang chủ - Quản lý tài sản</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/qlts.css">

	<link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
</head>

<body>

<div class="app-shell">

    <%@ include file="/user/sidebar.jsp" %>

    <div class="main-area">

        <%@ include file="/user/header.jsp" %>

        <main class="content">

            <div class="page-heading">
                <div>
                    <h1>Xin chào, <c:out
                        value="${sessionScope.taiKhoan.hoTen}"
                        default="Nhân viên"/>!</h1>
                    <p>Chào mừng bạn đến với hệ thống quản lý tài sản.</p>
                </div>

                <a href="${pageContext.request.contextPath}/TaiSan/CuaToi"
                   class="btn-primary">
                    <i class="bi bi-box-seam"></i>
                    Xem tài sản của tôi
                </a>
            </div>

            <!-- Thống kê tổng quan -->
            <section class="stats-grid">

                <div class="stat-card">
                    <div class="stat-icon blue">
                        <i class="bi bi-laptop"></i>
                    </div>
                    <div class="stat-info">
                        <span>Tài sản được cấp</span>
                        <h2>
                            <c:out value="${tongTaiSan}" default="0"/>
                        </h2>
                        <small>Tổng tài sản đang quản lý</small>
                    </div>
                </div>

                <div class="stat-card">
                    <div class="stat-icon orange">
                        <i class="bi bi-tools"></i>
                    </div>
                    <div class="stat-info">
                        <span>Yêu cầu đang xử lý</span>
                        <h2>
                            <c:out value="${yeuCauDangXuLy}" default="0"/>
                        </h2>
                        <small>Yêu cầu sửa chữa, bảo trì</small>
                    </div>
                </div>

                <div class="stat-card">
                    <div class="stat-icon green">
                        <i class="bi bi-check-circle"></i>
                    </div>
                    <div class="stat-info">
                        <span>Yêu cầu đã hoàn thành</span>
                        <h2>
                            <c:out value="${yeuCauHoanThanh}" default="0"/>
                        </h2>
                        <small>Yêu cầu đã được xử lý</small>
                    </div>
                </div>

                <div class="stat-card">
                    <div class="stat-icon purple">
                        <i class="bi bi-bell"></i>
                    </div>
                    <div class="stat-info">
                        <span>Thông báo mới</span>
                        <h2>
                            <c:out value="${thongBaoMoi}" default="0"/>
                        </h2>
                        <small>Thông báo chưa xem</small>
                    </div>
                </div>

            </section>

            <!-- Nội dung chính -->
            <section class="dashboard-grid">

                <div class="dashboard-panel">
                    <div class="panel-header">
                        <div>
                            <h3>Yêu cầu gần đây</h3>
                            <p>Theo dõi tình trạng các yêu cầu của bạn</p>
                        </div>

                        <a href="${pageContext.request.contextPath}/YeuCau/LichSu">
                            Xem tất cả
                        </a>
                    </div>

                    <div class="table-responsive">
                        <table class="data-table">
                            <thead>
                                <tr>
                                    <th>Mã yêu cầu</th>
                                    <th>Nội dung</th>
                                    <th>Ngày gửi</th>
                                    <th>Trạng thái</th>
                                </tr>
                            </thead>

                            <tbody>
                                <c:choose>
                                    <c:when test="${not empty danhSachYeuCau}">
                                        <c:forEach var="yc"
                                                   items="${danhSachYeuCau}">
                                            <tr>
                                                <td>
                                                    <c:out value="${yc.maYeuCau}"/>
                                                </td>
                                                <td>
                                                    <c:out value="${yc.noiDung}"/>
                                                </td>
                                                <td>
                                                    <c:out value="${yc.ngayGui}"/>
                                                </td>
                                                <td>
                                                    <span class="status-badge">
                                                        <c:out value="${yc.trangThai}"/>
                                                    </span>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </c:when>

                                    <c:otherwise>
                                        <tr>
                                            <td colspan="4" class="empty-data">
                                                Chưa có yêu cầu nào.
                                            </td>
                                        </tr>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>
                </div>

                <div class="dashboard-panel notification-panel">
                    <div class="panel-header">
                        <div>
                            <h3>Thông báo</h3>
                            <p>Cập nhật mới nhất từ hệ thống</p>
                        </div>

                        <a href="${pageContext.request.contextPath}/ThongBao/Index">
                            Xem tất cả
                        </a>
                    </div>

                    <div class="notification-list">
                        <c:choose>
                            <c:when test="${not empty danhSachThongBao}">
                                <c:forEach var="tb"
                                           items="${danhSachThongBao}">
                                    <div class="notification-item">
                                        <div class="notification-icon">
                                            <i class="bi bi-info-circle"></i>
                                        </div>

                                        <div class="notification-content">
                                            <strong>
                                                <c:out value="${tb.tieuDe}"/>
                                            </strong>
                                            <p>
                                                <c:out value="${tb.noiDung}"/>
                                            </p>
                                            <small>
                                                <c:out value="${tb.ngayTao}"/>
                                            </small>
                                        </div>
                                    </div>
                                </c:forEach>
                            </c:when>

                            <c:otherwise>
                                <div class="empty-data">
                                    Hiện chưa có thông báo mới.
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>

            </section>

        </main>

        <%@ include file="/user/footer.jsp" %>

    </div>
</div>

</body>
</html>