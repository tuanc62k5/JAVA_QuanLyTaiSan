<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ include file="/WEB-INF/views/admin/home/header.jsp" %>
<%@ include file="/WEB-INF/views/admin/home/sidebar.jsp" %>

<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/taikhoan.css">
<fmt:setLocale value="vi_VN" scope="page" />
<main id="main" class="main account-page">
    <div class="pagetitle account-heading">
        <div>
        <h1>Quản lý tài khoản</h1>
        <nav>
            <ol class="breadcrumb">
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/admin/home">Trang chủ</a></li>
                <li class="breadcrumb-item active" aria-current="page">Quản lý tài khoản</li>
            </ol>
        </nav>
        </div>
        <a class="btn btn-primary account-add" href="${pageContext.request.contextPath}/admin/taikhoan?action=create">
            <i class="bi bi-plus-lg" aria-hidden="true"></i> Thêm tài khoản
        </a>
    </div>

    <section class="section">
        <c:if test="${not empty success}">
            <div class="alert alert-success" role="alert"><c:out value="${success}" /></div>
        </c:if>
        <c:if test="${not empty error}">
            <div class="alert alert-danger" role="alert"><c:out value="${error}" /></div>
        </c:if>

        <c:if test="${not empty accountCounts}">
            <div class="account-metrics" aria-label="Thống kê toàn hệ thống">
                <div class="account-metric">
                    <i class="bi bi-people" aria-hidden="true"></i>
                    <div>Tổng tài khoản<strong>${accountCounts.total}</strong></div>
                </div>
                <div class="account-metric account-metric-active">
                    <i class="bi bi-check-circle" aria-hidden="true"></i>
                    <div>Đang hoạt động<strong>${accountCounts.active}</strong></div>
                </div>
                <div class="account-metric account-metric-locked">
                    <i class="bi bi-lock" aria-hidden="true"></i>
                    <div>Đã khóa<strong>${accountCounts.locked}</strong></div>
                </div>
            </div>
        </c:if>
        <div class="card">
            <div class="card-body">
                <h2 class="card-title">Danh sách tài khoản</h2>
                <form class="account-filters" method="get" action="${pageContext.request.contextPath}/admin/taikhoan">
                    <div class="account-search">
                        <label class="form-label" for="keyword">Tìm kiếm</label>
                        <div class="account-search-input">
                            <i class="bi bi-search" aria-hidden="true"></i>
                            <input class="form-control" type="search" id="keyword" name="keyword" maxlength="255"
                                   value="<c:out value='${keyword}' />" placeholder="Tên đăng nhập, họ tên, email, SĐT">
                        </div>
                    </div>
                    <div class="account-filter">
                        <label class="form-label" for="vaiTro">Vai trò</label>
                        <select class="form-select" id="vaiTro" name="vaiTro">
                            <option value="">Tất cả vai trò</option>
                            <option value="Admin" ${selectedVaiTro == 'Admin' ? 'selected' : ''}>Quản trị viên</option>
                            <option value="QuanLyTaiSan" ${selectedVaiTro == 'QuanLyTaiSan' ? 'selected' : ''}>Quản lý tài sản</option>
                            <option value="NhanVien" ${selectedVaiTro == 'NhanVien' ? 'selected' : ''}>Nhân viên</option>
                        </select>
                    </div>
                    <div class="account-filter">
                        <label class="form-label" for="trangThai">Trạng thái</label>
                        <select class="form-select" id="trangThai" name="trangThai">
                            <option value="">Tất cả trạng thái</option>
                            <option value="1" ${selectedTrangThai != null && selectedTrangThai == 1 ? 'selected' : ''}>Đang hoạt động</option>
                            <option value="0" ${selectedTrangThai != null && selectedTrangThai == 0 ? 'selected' : ''}>Đã khóa</option>
                        </select>
                    </div>
                    <div class="account-department">
                        <label class="form-label" for="pbId">Phòng ban</label>
                        <select class="form-select" id="pbId" name="pbId">
                            <option value="">Tất cả phòng ban</option>
                            <c:forEach var="pb" items="${phongBans}">
                                <option value="${pb.key}" ${selectedPhongBan == pb.key ? 'selected' : ''}><c:out value="${pb.value}" /></option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="account-filter-actions">
                        <button class="btn btn-primary" type="submit"><i class="bi bi-search me-1"></i> Tìm kiếm</button>
                        <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/admin/taikhoan"><i class="bi bi-arrow-clockwise" aria-hidden="true"></i> Đặt lại</a>
                    </div>
                </form>

                <div class="table-responsive account-table-scroll" role="region" aria-label="Danh sách tài khoản" tabindex="0">
                    <table id="account-table" class="table table-hover align-middle account-table"
                           data-paginate="${not empty listTK}" data-count="${listTK.size()}">
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Tài khoản / Họ tên</th>
                                <th>Email / Số điện thoại</th>
                                <th>Vai trò</th>
                                <th>Phòng ban</th>
                                <th>Trạng thái</th>
                                <th>Ngày tạo</th>
                                <th>Thao tác</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="tk" items="${listTK}">
                                <tr>
                                    <td>${tk.tkId}</td>
                                    <td data-content="<c:out value='${tk.tenDangNhap}' />">
                                        <div class="account-identity">
                                            <strong class="account-clip" title="<c:out value='${tk.tenDangNhap}' />"><c:out value="${tk.tenDangNhap}" /></strong>
                                        <c:if test="${tk.tkId == sessionScope.account.tkId}">
                                            <span class="badge account-self">Bạn</span>
                                        </c:if>
                                        </div>
                                        <small class="account-clip" title="<c:out value='${tk.hoTen}' />"><c:out value="${tk.hoTen}" /></small>
                                    </td>
                                    <td data-content="<c:out value='${tk.email}' />">
                                        <span class="account-clip" title="<c:out value='${tk.email}' />"><c:out value="${tk.email}" default="—" /></span>
                                        <small class="account-clip" title="<c:out value='${tk.soDienThoai}' />"><c:out value="${tk.soDienThoai}" /></small>
                                    </td>
                                    <td><span class="account-badge ${tk.vaiTro == 'Admin' ? 'account-role-admin' : ''}">
                                        <c:choose>
                                            <c:when test="${tk.vaiTro == 'Admin'}">Quản trị viên</c:when>
                                            <c:when test="${tk.vaiTro == 'QuanLyTaiSan'}">Quản lý tài sản</c:when>
                                            <c:otherwise>Nhân viên</c:otherwise>
                                        </c:choose>
                                    </span></td>
                                    <td><span class="account-clip" title="<c:out value='${tk.tenPhongBan}' />"><c:out value="${tk.tenPhongBan}" default="Chưa phân phòng ban" /></span></td>
                                    <td>
                                        <span class="account-badge account-status ${tk.trangThai == 1 ? 'account-status-active' : 'account-status-locked'}">
                                            ${tk.trangThai == 1 ? 'Đang hoạt động' : 'Đã khóa'}
                                        </span>
                                    </td>
                                    <td class="account-date" data-content="${empty tk.ngayTao ? 0 : tk.ngayTao.time}">
                                        <fmt:formatDate value="${tk.ngayTao}" pattern="dd/MM/yyyy" />
                                        <small><fmt:formatDate value="${tk.ngayTao}" pattern="HH:mm" /></small>
                                    </td>
                                    <td>
                                        <div class="account-actions">
                                            <c:url var="editUrl" value="/admin/taikhoan">
                                                <c:param name="action" value="edit" />
                                                <c:param name="id" value="${tk.tkId}" />
                                            </c:url>
                                            <a class="btn btn-sm btn-outline-primary" href="<c:out value='${editUrl}' />" title="Sửa tài khoản" aria-label="Sửa tài khoản">
                                                <i class="bi bi-pencil-square" aria-hidden="true"></i>
                                            </a>
                                            <c:choose>
                                                <c:when test="${tk.tkId == sessionScope.account.tkId}">
                                                    <button class="btn btn-sm btn-outline-secondary" type="button" disabled
                                                            title="Không thể tự khóa tài khoản đang đăng nhập" aria-label="Không thể tự khóa"><i class="bi bi-lock" aria-hidden="true"></i></button>
                                                    <button class="btn btn-sm btn-outline-secondary" type="button" disabled
                                                            title="Không thể tự xóa tài khoản đang đăng nhập" aria-label="Không thể tự xóa"><i class="bi bi-trash" aria-hidden="true"></i></button>
                                                </c:when>
                                                <c:otherwise>
                                                    <form method="post" action="${pageContext.request.contextPath}/admin/taikhoan"
                                                          data-account-confirm="${tk.trangThai == 1 ? 'Khóa tài khoản' : 'Mở khóa tài khoản'}"
                                                          onsubmit="return confirm('Bạn có chắc muốn thay đổi trạng thái tài khoản này?');">
                                                        <input type="hidden" name="action" value="status">
                                                        <input type="hidden" name="id" value="${tk.tkId}">
                                                        <input type="hidden" name="trangThai" value="${tk.trangThai == 1 ? 0 : 1}">
                                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.taiKhoanCsrfToken}' />">
                                                        <button class="btn btn-sm ${tk.trangThai == 1 ? 'account-lock' : 'btn-outline-success'}" type="submit"
                                                                title="${tk.trangThai == 1 ? 'Khóa tài khoản' : 'Mở khóa tài khoản'}"
                                                                aria-label="${tk.trangThai == 1 ? 'Khóa tài khoản' : 'Mở khóa tài khoản'}">
                                                            <i class="bi ${tk.trangThai == 1 ? 'bi-lock' : 'bi-unlock'}" aria-hidden="true"></i>
                                                        </button>
                                                    </form>
                                                    <form method="post" action="${pageContext.request.contextPath}/admin/taikhoan"
                                                          data-account-confirm="Xóa tài khoản"
                                                          onsubmit="return confirm('Bạn có chắc chắn muốn xóa tài khoản này không?');">
                                                        <input type="hidden" name="action" value="delete">
                                                        <input type="hidden" name="tkId" value="${tk.tkId}">
                                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.taiKhoanCsrfToken}' />">
                                                        <button class="btn btn-sm btn-outline-danger" type="submit" title="Xóa tài khoản" aria-label="Xóa tài khoản">
                                                            <i class="bi bi-trash" aria-hidden="true"></i>
                                                        </button>
                                                    </form>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                            <c:if test="${empty listTK}">
                                <tr>
                                    <td colspan="8" class="account-empty">
                                        ${empty error ? 'Không tìm thấy tài khoản phù hợp.' : 'Chưa tải được danh sách tài khoản.'}
                                    </td>
                                </tr>
                            </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </section>
    <div class="modal fade" id="account-confirm-dialog" tabindex="-1" aria-hidden="true"
         aria-labelledby="account-confirm-title">
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
                <div class="modal-header">
                    <h2 class="modal-title h5" id="account-confirm-title">Xác nhận thao tác</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button>
                </div>
                <div class="modal-body" id="account-confirm-message"></div>
                <div class="modal-footer">
                    <button class="btn btn-outline-secondary" type="button" data-bs-dismiss="modal">Hủy</button>
                    <button class="btn btn-primary" type="button" id="account-confirm-submit">Xác nhận</button>
                </div>
            </div>
        </div>
    </div>
</main>

<script src="${pageContext.request.contextPath}/assets/js/taikhoan.js" defer></script>
<%@ include file="/WEB-INF/views/admin/home/footer.jsp" %>