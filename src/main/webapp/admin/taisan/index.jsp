
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<%@ include file="/admin/home/header.jsp" %>
<%@ include file="/admin/home/sidebar.jsp" %>

<main id="main" class="main">

    <div class="pagetitle">
        <h1>Quản lý tài sản</h1>
        <nav>
            <ol class="breadcrumb">
                <li class="breadcrumb-item">
                    <a href="${pageContext.request.contextPath}/admin/home">
                        Home
                    </a>
                </li>
                <li class="breadcrumb-item active">
                    Danh sách tài sản
                </li>
            </ol>
        </nav>
    </div>

    <section class="section">
        <div class="row">
            <div class="col-lg-12">

                <div class="card">
                    <div class="card-body">

                        <h5 class="card-title">
                            Bảng thông tin tài sản
                        </h5>

                        <div class="table-responsive">
                            <table class="table datatable">

                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Mã tài sản</th>
                                        <th>Tên tài sản</th>
                                        <th>Mã danh mục</th>
                                        <th>Ngày mua</th>
                                        <th>Nguyên giá</th>
                                        <th>Tình trạng</th>
                                        <th>Trạng thái</th>
                                        <th>Vị trí</th>
                                        <th>Quản lý</th>
                                    </tr>
                                </thead>

                                <tbody>

                                    <c:forEach var="ts" items="${listTS}">
                                        <tr>

                                            <td>${ts.id}</td>

                                            <td>${ts.maTaiSan}</td>

                                            <td>${ts.tenTaiSan}</td>

                                            <td>${ts.danhMucId}</td>

                                            <td>${ts.ngayMua}</td>

                                            <td>
                                                <c:out value="${ts.nguyenGia}" />
                                            </td>

                                            <td>${ts.tinhTrang}</td>

                                            <td>${ts.trangThai}</td>

                                            <td>
                                                <c:out value="${ts.viTri}" />
                                            </td>

                                            <td>
                                                <c:choose>
                                                    <c:when test="${ts.dangQuanLy}">
                                                        <span class="badge bg-success">
                                                            Đang quản lý
                                                        </span>
                                                    </c:when>

                                                    <c:otherwise>
                                                        <span class="badge bg-secondary">
                                                            Ngừng quản lý
                                                        </span>
                                                    </c:otherwise>
                                                </c:choose>
                                            </td>

                                        </tr>
                                    </c:forEach>

                                    <c:if test="${empty listTS}">
                                        <tr>
                                            <td colspan="10" class="text-center">
                                                Chưa có dữ liệu tài sản
                                            </td>
                                        </tr>
                                    </c:if>

                                </tbody>

                            </table>
                        </div>

                    </div>
                </div>

            </div>
        </div>
    </section>

</main>

<%@ include file="/admin/home/footer.jsp" %>