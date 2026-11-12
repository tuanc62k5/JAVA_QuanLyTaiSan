<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="header.jsp" %>
<%@ include file="sidebar.jsp" %>

<main id="main" class="main">

  <div class="pagetitle">
    <h1>Tổng quan</h1>
    <nav>
      <ol class="breadcrumb">
        <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/admin/home">Home</a></li>
        <li class="breadcrumb-item active">Tổng quan</li>
      </ol>
    </nav>
  </div>

  <section class="section dashboard">
    <div class="row">
      <!-- Đặt nội dung trang, bảng biểu, thống kê tài sản của bạn ở đây -->
      <div class="col-12">
        <div class="card">
          <div class="card-body">
            <h5 class="card-title">Nội dung quản lý tài sản</h5>
            <p>Chào mừng bạn đến với hệ thống quản lý tài sản.</p>
          </div>
        </div>
      </div>
    </div>
  </section>

</main>

<%@ include file="footer.jsp" %>