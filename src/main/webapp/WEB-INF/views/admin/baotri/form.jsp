<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8"	language="java"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>

<c:url var="baoTriUrl" value="/admin/baotri" />
<c:set var="editing" value="${bt.btId > 0}" />

<jsp:include page="/WEB-INF/views/admin/home/header.jsp" />
<jsp:include page="/WEB-INF/views/admin/home/sidebar.jsp" />

<main id="main" class="main">

	<div class="pagetitle">

		<h1>${editing ? 'Cập nhật phiếu bảo trì' : 'Thêm phiếu bảo trì'}</h1>

		<nav>
			<ol class="breadcrumb">

				<li class="breadcrumb-item"><a
					href="${pageContext.request.contextPath}/admin/home"> Trang chủ
				</a></li>

				<li class="breadcrumb-item"><a href="${baoTriUrl}">Bảo trì tài sản</a></li>

				<li class="breadcrumb-item active">${editing ? 'Cập nhật' : 'Thêm mới'}</li>

			</ol>
		</nav>

	</div>

	<section class="section">

		<div class="card col-xl-9">
			<div class="card-body pt-4">

				<h5 class="card-title pt-0">Thông tin phiếu bảo trì</h5>

				<c:if test="${not empty error}">
					<div class="alert alert-danger" role="alert">
						<c:out value="${error}" />
					</div>
				</c:if>

				<form action="${baoTriUrl}" method="post" class="row g-3">

					<input type="hidden" name="action" value="${editing ? 'edit' : 'create'}">
					<input type="hidden" name="btId" value="${bt.btId}">
					<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.baoTriCsrfToken}' />">

					<div class="col-md-6">
						<label for="maPhieu" class="form-label"> Mã phiếu 
						<span class="text-danger">*</span>
						</label> <input type="text" id="maPhieu" name="maPhieu"	class="form-control" maxlength="30" required
							placeholder="Ví dụ: BT006" value="<c:out value='${bt.maPhieu}' />">
					</div>

					<div class="col-md-6">

						<label for="tsId" class="form-label"> Tài sản 
							<span class="text-danger">*</span>
						</label>
						<select id="tsId" name="tsId" class="form-select" required>
						
							<option value="">-- Chọn tài sản --</option>

							<c:forEach var="ts" items="${listTaiSan}">

								<option value="${ts.tsId}"
									${bt.tsId == ts.tsId ? 'selected' : ''}>

									<c:out value="${ts.displayText}" />

								</option>

							</c:forEach>

						</select>

					</div>

					<div class="col-md-6">

						<label for="ngayBaoTri" class="form-label"> Ngày bảo trì <span
							class="text-danger">*</span>
						</label> <input type="date" id="ngayBaoTri" name="ngayBaoTri"
							class="form-control" required value="${bt.ngayBaoTri}">

					</div>

					<div class="col-md-6">

						<label for="ngayHoanThanh" class="form-label"> Ngày hoàn
							thành </label> <input type="date" id="ngayHoanThanh" name="ngayHoanThanh"
							class="form-control" value="${bt.ngayHoanThanh}">

					</div>

					<div class="col-md-6">

						<label for="donViBaoTri" class="form-label"> Đơn vị bảo
							trì </label> <input type="text" id="donViBaoTri" name="donViBaoTri"
							class="form-control" maxlength="150"
							value="<c:out value='${bt.donViBaoTri}' />">

					</div>

					<div class="col-md-6">

						<label for="chiPhi" class="form-label"> Chi phí (VNĐ) </label> <input
							type="number" id="chiPhi" name="chiPhi" class="form-control"
							min="0" max="9999999999999.99" step="0.01" value="${bt.chiPhi}">

					</div>

					<div class="col-12">

						<label for="lyDo" class="form-label"> Lý do bảo trì <span
							class="text-danger">*</span>
						</label>

						<textarea id="lyDo" name="lyDo" class="form-control" rows="3"
							required><c:out value="${bt.lyDo}" /></textarea>

					</div>

					<div class="col-12">

						<label for="noiDung" class="form-label"> Nội dung bảo trì
						</label>

						<textarea id="noiDung" name="noiDung" class="form-control"
							rows="3"><c:out value="${bt.noiDung}" /></textarea>

					</div>

					<div class="col-12">

						<label for="ghiChu" class="form-label"> Ghi chú </label>

						<textarea id="ghiChu" name="ghiChu" class="form-control" rows="3"><c:out
								value="${bt.ghiChu}" /></textarea>

					</div>

					<div class="col-md-6">

						<label for="trangThai" class="form-label"> Trạng thái <span
							class="text-danger">*</span>
						</label> <select id="trangThai" name="trangThai" class="form-select"
							required>

							<option value="ChoXuLy"
								${bt.trangThai == 'ChoXuLy' ? 'selected' : ''}>Chờ xử
								lý</option>

							<option value="DangBaoTri"
								${bt.trangThai == 'DangBaoTri' ? 'selected' : ''}>Đang
								bảo trì</option>

							<option value="HoanThanh"
								${bt.trangThai == 'HoanThanh' ? 'selected' : ''}>Hoàn
								thành</option>

							<option value="Huy" ${bt.trangThai == 'Huy' ? 'selected' : ''}>
								Đã hủy</option>

						</select>

					</div>

					<div class="col-12 d-flex gap-2 mt-4">

						<button type="submit" class="btn btn-primary">

							<i class="bi bi-save me-1"></i> ${editing ? 'Cập nhật' : 'Lưu phiếu bảo trì'}

						</button>

						<a href="${baoTriUrl}" class="btn btn-outline-secondary"> Quay lại </a>

					</div>

				</form>

			</div>
		</div>

	</section>

</main>

<jsp:include page="/WEB-INF/views/admin/home/footer.jsp" />