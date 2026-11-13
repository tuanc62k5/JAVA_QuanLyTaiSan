
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    String ctx = request.getContextPath();

    String pageTitle = (String) request.getAttribute("pageTitle");

    if (pageTitle == null) {
        pageTitle = "Tổng quan";
    }
%>

<header class="topbar">

    <div class="topbar-left">

        <div class="header-title">
            <span>HỆ THỐNG QUẢN LÝ TÀI SẢN</span>
            <h2><%= pageTitle %></h2>
        </div>

    </div>

    <div class="topbar-right">

        <a href="<%= ctx %>/user/thongbao"
           class="notification-button"
           title="Thông báo">
            <i class="bi bi-bell"></i>
        </a>

        <div class="user-chip">

            <div class="avatar">
                NV
            </div>

            <div class="user-details">
                <strong>Nhân viên</strong>
                <span>Employee</span>
            </div>

        </div>

        <a href="<%= ctx %>/logout"
           class="notification-button"
           title="Đăng xuất">
            <i class="bi bi-box-arrow-right"></i>
        </a>

    </div>

</header>