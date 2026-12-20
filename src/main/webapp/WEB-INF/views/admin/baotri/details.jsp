<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt"%>

<fmt:setLocale value="vi_VN" scope="page" />
<c:url var="baoTriUrl" value="/admin/baotri" />

<jsp:include page="/WEB-INF/views/admin/home/header.jsp" />
<jsp:include page="/WEB-INF/views/admin/home/sidebar.jsp" />

<main id="main" class="main">

	<div
		class="pagetitle d-flex justify-content-between align-items-center flex-wrap gap-2">

		<div>
			<h1>Chi tiết phiếu bảo trì</h1>

			<nav>
				<ol class="breadcrumb">
					<li class="breadcrumb-item"><a
						href="${pageContext.request.contextPath}/admin/home"> Trang
							chủ </a></li>
					<li class="breadcrumb-item"><a href="${baoTriUrl}">Bảo trì
							tài sản</a></li>
					<li class="breadcrumb-item active">Chi tiết</li>
				</ol>
			</nav>
		</div>

	</div>

	<section class="section">

		<div class="card">
			<div class="card-body pt-4">

				<div class="row align-items-center g-3">

					<div class="col-md-5">
						<div class="d-flex align-items-center gap-3">

							<div class="bg-light text-primary rounded p-3">
								<i class="bi bi-tools fs-3"></i>
							</div>

							<div>
								<small class="text-muted">Mã phiếu bảo trì</small>

								<h4 class="fw-bold text-primary mb-1">
									<c:out value="${bt.maPhieu}" />
								</h4>

								<span class="text-muted"> <c:out value="${bt.tenTaiSan}" />
								</span>
							</div>

						</div>
					</div>

					<div class="col-md-3">

						<div class="bg-light rounded p-3">

							<div class="text-muted small mb-2">Trạng thái</div>

							<span class="badge ${bt.badgeClass} fs-6"> <c:out
									value="${bt.trangThaiLabel}" />
							</span>

						</div>

					</div>

					<div class="col-md-4">

						<div class="bg-light rounded p-3">

							<div class="text-muted small mb-1">Chi phí bảo trì</div>

							<h4 class="text-success fw-bold mb-0">
								<fmt:formatNumber value="${bt.chiPhi}" maxFractionDigits="2" />
								đ
							</h4>

						</div>

					</div>

				</div>

			</div>
		</div>

		<div class="row g-3">

			<!-- Cột trái -->
			<div class="col-lg-7">

				<div class="card h-100 mb-0">

					<div class="card-body">

						<h5 class="card-title">
							<i class="bi bi-info-circle me-2"></i> Thông tin phiếu bảo trì
						</h5>

						<div class="row g-3">

							<div class="col-sm-6">
								<small class="text-muted">Mã tài sản</small>
								<p class="fw-semibold mt-1 mb-0">
									<c:out value="${bt.maTaiSan}" />
								</p>
							</div>

							<div class="col-sm-6">
								<small class="text-muted">Tên tài sản</small>
								<p class="fw-semibold mt-1 mb-0">
									<c:out value="${bt.tenTaiSan}" />
								</p>
							</div>

							<div class="col-12">
								<hr class="my-1">
							</div>

							<div class="col-sm-6">
								<small class="text-muted">Ngày bảo trì</small>

								<p class="fw-semibold mt-1 mb-0">
									<i class="bi bi-calendar-event text-primary me-1"></i>

									<fmt:formatDate value="${bt.ngayBaoTri}" pattern="dd/MM/yyyy" />
								</p>
							</div>

							<div class="col-sm-6">
								<small class="text-muted">Ngày hoàn thành</small>

								<p class="fw-semibold mt-1 mb-0">

									<c:choose>
										<c:when test="${empty bt.ngayHoanThanh}">
											<span class="text-muted fw-normal"> Chưa có </span>
										</c:when>

										<c:otherwise>
											<i class="bi bi-calendar-check text-success me-1"></i>

											<fmt:formatDate value="${bt.ngayHoanThanh}"
												pattern="dd/MM/yyyy" />
										</c:otherwise>
									</c:choose>

								</p>
							</div>

							<div class="col-12">
								<hr class="my-1">
							</div>

							<div class="col-sm-6">
								<small class="text-muted">Đơn vị bảo trì</small>

								<p class="fw-semibold mt-1 mb-0 text-break">
									<i class="bi bi-building text-primary me-1"></i>

									<c:out
										value="${empty bt.donViBaoTri
                                        ? 'Chưa cập nhật' : bt.donViBaoTri}" />
								</p>
							</div>

							<div class="col-sm-6">
								<small class="text-muted">Người lập phiếu</small>

								<p class="fw-semibold mt-1 mb-0">
									<i class="bi bi-person-circle text-primary me-1"></i>

									<c:out value="${bt.tenNguoiLap}" />
								</p>
							</div>

						</div>

					</div>

				</div>

			</div>

			<div class="col-lg-5">

				<div class="card h-100 mb-0">

					<div class="card-body">

						<h5 class="card-title">
							<i class="bi bi-clipboard-data me-2"></i> Nội dung bảo trì
						</h5>

						<div class="mb-3">

							<div class="fw-semibold mb-2">Lý do bảo trì</div>

							<div class="bg-light rounded border p-3 text-break">
								<c:out
									value="${empty bt.lyDo
                                    ? 'Chưa cập nhật' : bt.lyDo}" />
							</div>

						</div>

						<div class="mb-3">

							<div class="fw-semibold mb-2">Công việc bảo trì</div>

							<div class="bg-light rounded border p-3 text-break">
								<c:out
									value="${empty bt.noiDung
                                    ? 'Chưa cập nhật' : bt.noiDung}" />
							</div>

						</div>

						<div>

							<div class="fw-semibold mb-2">Ghi chú</div>

							<div class="bg-light rounded border p-3 text-break">
								<c:out
									value="${empty bt.ghiChu
                                    ? 'Không có ghi chú' : bt.ghiChu}" />
							</div>

						</div>

					</div>

				</div>

			</div>

		</div>

		<div class="d-flex justify-content-end gap-2 mt-4">

			<a href="${baoTriUrl}" class="btn btn-outline-secondary"> <i
				class="bi bi-arrow-left me-1"></i> Quay lại
			</a>
			<a href="${baoTriUrl}?action=edit&amp;id=${bt.btId}"
				class="btn btn-primary"> <i class="bi bi-pencil-square me-1"></i>
				Sửa phiếu
			</a>

		</div>

	</section>

</main>

<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />