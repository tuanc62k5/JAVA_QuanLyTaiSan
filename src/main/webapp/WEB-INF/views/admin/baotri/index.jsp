<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8"
	language="java"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt"%>

<fmt:setLocale value="vi_VN" scope="page" />
<c:url var="baoTriUrl" value="/admin/baotri" />

<jsp:include page="/WEB-INF/views/admin/home/header.jsp" />
<jsp:include page="/WEB-INF/views/admin/home/sidebar.jsp" />

<main id="main" class="main">

	<div class="pagetitle">
		<h1>Quản lý bảo trì tài sản</h1>

		<nav>
			<ol class="breadcrumb">
				<li class="breadcrumb-item"><a
					href="${pageContext.request.contextPath}/admin/home">Trang chủ</a>
				</li>
				<li class="breadcrumb-item active">Bảo trì tài sản</li>
			</ol>
		</nav>
	</div>

	<c:if test="${not empty sessionScope.baoTriSuccessMsg}">
		<div class="alert alert-success" role="status">
			<c:out value="${sessionScope.baoTriSuccessMsg}" />
		</div>
		<c:remove var="baoTriSuccessMsg" scope="session" />
	</c:if>

	<section class="section">
		<div class="card">
			<div class="card-body">

				<div
					class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">

					<h5 class="card-title mb-0">Danh sách phiếu bảo trì</h5>

					<a href="${baoTriUrl}?action=create" class="btn btn-primary"> <i
						class="bi bi-plus-circle me-1"></i> Thêm phiếu bảo trì
					</a>

				</div>

				<form method="get" action="${baoTriUrl}" class="row g-3 mb-4">

					<div class="col-md-4">
						<label class="form-label">Từ khóa</label> <input type="text"
							name="keyword" class="form-control" maxlength="150"
							value="<c:out value='${keyword}' />"
							placeholder="Mã phiếu, tài sản, đơn vị...">
					</div>

					<div class="col-md-3">
						<label class="form-label">Tài sản</label> <select name="taiSanId"
							class="form-select">

							<option value="">Tất cả tài sản</option>

							<c:forEach var="ts" items="${listTaiSan}">
								<option value="${ts.tsId}"
									${taiSanId == ts.tsId ? 'selected' : ''}>
									<c:out value="${ts.displayText}" />
								</option>
							</c:forEach>

						</select>
					</div>

					<div class="col-md-2">
						<label class="form-label">Trạng thái</label> <select
							name="trangThai" class="form-select">

							<option value="">Tất cả trạng thái</option>

							<option value="ChoXuLy"
								${trangThai == 'ChoXuLy' ? 'selected' : ''}>Chờ xử lý</option>

							<option value="DangBaoTri"
								${trangThai == 'DangBaoTri' ? 'selected' : ''}>Đang bảo
								trì</option>

							<option value="HoanThanh"
								${trangThai == 'HoanThanh' ? 'selected' : ''}>Hoàn
								thành</option>

							<option value="Huy" ${trangThai == 'Huy' ? 'selected' : ''}>
								Đã hủy</option>

						</select>
					</div>

					<div class="col-md-3 d-flex align-items-end gap-2">

						<button class="btn btn-primary" type="submit">Tìm kiếm</button>

						<a href="${baoTriUrl}" class="btn btn-outline-secondary"> Đặt
							lại </a>

					</div>

				</form>

				<div class="d-flex justify-content-between flex-wrap gap-2 mb-3">

					<span> <strong>${listBaoTri.size()}</strong> phiếu bảo trì
						phù hợp
					</span> <span> Tổng chi phí bảo trì: <strong> <fmt:formatNumber
								value="${tongChiPhi}" maxFractionDigits="2" /> đ
					</strong>
					</span>

				</div>

				<div class="table-responsive">

					<table class="table table-hover align-middle">

						<thead>
							<tr>
								<th>Mã phiếu</th>
								<th>Tài sản</th>
								<th>Ngày bảo trì</th>
								<th>Ngày hoàn thành</th>
								<th>Đơn vị bảo trì</th>
								<th class="text-end">Chi phí</th>
								<th>Trạng thái</th>
								<th class="text-nowrap">Thao tác</th>
							</tr>
						</thead>

						<tbody>

							<c:if test="${empty listBaoTri}">
								<tr>
									<td colspan="8" class="text-center text-muted py-5">Không
										tìm thấy phiếu bảo trì nào.</td>
								</tr>
							</c:if>

							<c:forEach var="item" items="${listBaoTri}">

								<tr>

									<td><a
										href="${baoTriUrl}?action=details&amp;id=${item.btId}"> <strong>
												<c:out value="${item.maPhieu}" />
										</strong>
									</a></td>

									<td>
										<div>
											<c:out value="${item.tenTaiSan}" />
										</div> <small class="text-muted"> <c:out
												value="${item.maTaiSan}" />
									</small>
									</td>

									<td class="text-nowrap"><fmt:formatDate
											value="${item.ngayBaoTri}" pattern="dd/MM/yyyy" /></td>

									<td class="text-nowrap"><c:choose>
											<c:when test="${empty item.ngayHoanThanh}">
                                                -
                                            </c:when>

											<c:otherwise>
												<fmt:formatDate value="${item.ngayHoanThanh}"
													pattern="dd/MM/yyyy" />
											</c:otherwise>
										</c:choose></td>

									<td><c:out
											value="${empty item.donViBaoTri
                                            ? '-' : item.donViBaoTri}" />
									</td>

									<td class="text-end text-nowrap"><fmt:formatNumber
											value="${item.chiPhi}" maxFractionDigits="2" /> đ</td>

									<td><span class="badge ${item.badgeClass}"> <c:out
												value="${item.trangThaiLabel}" />
									</span></td>

									<td class="text-nowrap"><a
										href="${baoTriUrl}?action=details&amp;id=${item.btId}"
										class="btn btn-sm btn-outline-primary"> Xem </a> <a
										href="${baoTriUrl}?action=edit&amp;id=${item.btId}"
										class="btn btn-sm btn-outline-secondary"> Sửa </a>

										<form action="${baoTriUrl}" method="post" class="d-inline"
											onsubmit="return confirm('Bạn có chắc chắn muốn xóa phiếu bảo trì này?');">

											<input type="hidden" name="action" value="delete"> <input
												type="hidden" name="btId" value="${item.btId}"> <input
												type="hidden" name="csrfToken"
												value="<c:out value='${sessionScope.baoTriCsrfToken}' />">

											<button type="submit" class="btn btn-sm btn-outline-danger">
												Xóa</button>

										</form></td>

								</tr>

							</c:forEach>

						</tbody>
					</table>

				</div>
			</div>
		</div>
	</section>

</main>

<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />