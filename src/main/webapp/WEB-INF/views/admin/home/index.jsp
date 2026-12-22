<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ include file="header.jsp" %>
<%@ include file="sidebar.jsp" %>
<fmt:setLocale value="vi_VN" scope="page" />
<c:url var="home" value="/admin/home" />
<c:url var="filtered" value="/admin/home">
  <c:param name="period" value="${selectedPeriod}" />
  <c:param name="fromDate" value="${inputFrom}" />
  <c:param name="toDate" value="${inputTo}" />
  <c:param name="departmentId" value="${selectedDepartment}" />
</c:url>
<link rel="stylesheet" href="<c:url value='/assets/css/dashboard.css' />">
<main id="main" class="main asset-dashboard">
  <div class="dash-heading">
    <div>
      <h1>Tổng quan tài sản</h1>
      <p>Theo dõi tình trạng, biến động và nguyên giá tài sản trong hệ thống.</p>
    </div>
    <c:if test="${not empty dashboard}">
      <a class="btn btn-primary" href="<c:out value='${filtered}' />&amp;action=export">
        <i class="bi bi-download" aria-hidden="true"></i> Xuất báo cáo
      </a>
    </c:if>
  </div>
  <c:if test="${not empty error}"><div class="alert alert-danger" role="alert"><c:out value="${error}" /></div></c:if>

  <c:choose>
    <c:when test="${not empty mode}">
      <%@ include file="dashboard-list.jspf" %>
    </c:when>
    <c:otherwise>
      <form class="dash-card dash-filters" method="get" action="${home}">
        <nav class="dash-periods" aria-label="Khoảng thời gian nhanh">
          <c:forEach var="p" items="${periods}">
            <c:url var="quick" value="/admin/home">
              <c:param name="period" value="${p}" />
              <c:param name="departmentId" value="${selectedDepartment}" />
            </c:url>
            <a href="<c:out value='${quick}' />" class="${selectedPeriod == p ? 'selected' : ''}"
               aria-current="${selectedPeriod == p ? 'true' : 'false'}">${periodLabels[p]}</a>
          </c:forEach>
        </nav>
        <div class="dash-input"><label for="fromDate">Từ ngày</label><input type="date" id="fromDate" name="fromDate" class="form-control" value="${inputFrom}"></div>
        <div class="dash-input"><label for="toDate">Đến ngày</label><input type="date" id="toDate" name="toDate" class="form-control" value="${inputTo}"></div>
        <div class="dash-input">
          <label for="departmentId">Phòng ban</label>
          <select id="departmentId" name="departmentId" class="form-select">
            <option value="">Tất cả phòng ban</option>
            <c:forEach var="d" items="${departments}"><option value="${d.id()}" ${selectedDepartment == d.id() ? 'selected' : ''}><c:out value="${d.name()}" /></option></c:forEach>
          </select>
        </div>
        <div class="dash-filter-actions"><button type="submit" class="btn btn-primary">Áp dụng</button><a class="btn btn-outline-secondary" href="${home}">Đặt lại</a></div>
      </form>
      <c:if test="${not empty dashboard}">
        <p class="dash-scope">Chỉ số, nguyên giá và phân bổ theo hiện trạng. Khoảng ngày chỉ lọc biến động và hoạt động.
          <c:if test="${not empty selectedDepartment}"> Hoạt động chỉ gồm chứng từ có phòng ban đã chọn.</c:if>
        </p>
        <section class="dash-metrics" aria-label="Chỉ số hiện tại">
          <c:forEach var="m" items="${dashboard.metrics()}">
            <a class="dash-card dash-metric dash-${m.key()}" href="<c:out value='${filtered}' />&amp;action=assets&amp;key=${m.key()}">
              <span class="dash-icon"><i class="bi bi-${m.icon()}" aria-hidden="true"></i></span>
              <span class="dash-metric-text">${m.label()}<strong>${m.count()}</strong><small>Xem chi tiết <i class="bi bi-arrow-right" aria-hidden="true"></i></small></span>
            </a>
          </c:forEach>
        </section>

        <div class="dash-grid dash-grid-top">
          <section class="dash-card dash-panel">
            <h2>Biến động tài sản</h2>
            <p>Tài sản nhập mới và lượt cấp phát theo ngày trên chứng từ</p>
            <c:choose>
              <c:when test="${empty dashboard.trend()}"><p class="dash-empty">Không có dữ liệu biến động trong kỳ.</p></c:when>
              <c:otherwise>
                <div class="dash-trend"><canvas data-chart="trend" hidden aria-label="Biểu đồ biến động tài sản" role="img"></canvas></div>
                <details open class="dash-chart-data">
                  <summary>Bảng số liệu</summary>
                  <div class="table-responsive"><table class="table table-sm mb-0" id="trend-data">
                    <thead><tr><th scope="col">Kỳ</th><th scope="col">Nhập mới</th><th scope="col">Lượt cấp phát</th></tr></thead>
                    <tbody><c:forEach var="point" items="${dashboard.trend()}">
                      <tr><th scope="row"><c:out value="${point.label()}" /></th><td>${point.imports()}</td><td>${point.allocations()}</td></tr>
                    </c:forEach></tbody>
                  </table></div>
                </details>
              </c:otherwise>
            </c:choose>
          </section>
          <section class="dash-card dash-panel">
            <h2>Tình trạng kỹ thuật</h2>
            <p>Tài sản đang quản lý, loại trừ tài sản đã thanh lý</p>
            <c:choose>
              <c:when test="${dashboard.technicalTotal() == 0}"><p class="dash-empty">Không có tài sản trong phạm vi này.</p></c:when>
              <c:otherwise>
                <div class="dash-donut-layout">
                  <div class="dash-donut" data-center="${dashboard.technicalTotal()}"><canvas data-chart="technical" hidden role="img" aria-label="Biểu đồ tình trạng kỹ thuật"></canvas></div>
                  <ul class="dash-legend" id="technical-data">
                    <c:forEach var="g" items="${dashboard.technical()}">
                      <li data-count="${g.count()}"><span class="dash-dot" aria-hidden="true"></span><span class="dash-group-label"><c:out value="${g.label()}" /></span><strong>${g.count()}</strong><span><fmt:formatNumber value="${g.percent()}" maxFractionDigits="1" />%</span></li>
                    </c:forEach>
                  </ul>
                </div>
              </c:otherwise>
            </c:choose>
          </section>
        </div>

        <div class="dash-grid">
          <section class="dash-card dash-panel">
            <h2>Giá trị theo danh mục</h2>
            <p>Nguyên giá toàn bộ tài sản trong phạm vi · <strong><fmt:formatNumber value="${dashboard.value()}" /> ₫</strong></p>
            <c:if test="${empty dashboard.categories()}"><p class="dash-empty">Không có dữ liệu danh mục.</p></c:if>
            <ul class="dash-bars">
              <c:forEach var="g" items="${dashboard.categories()}">
                <li><span><c:out value="${g.label()}" /><small>${g.count()} tài sản</small></span>
                  <progress value="${g.percent()}" max="100" aria-label="Nguyên giá so với danh mục lớn nhất"></progress>
                  <strong><fmt:formatNumber value="${g.value()}" /> ₫</strong></li>
              </c:forEach>
            </ul>
          </section>
          <section class="dash-card dash-panel">
            <h2>Tài sản theo phòng ban</h2>
            <p>Phân theo trách nhiệm đã xác minh còn hiệu lực</p>
            <c:choose>
              <c:when test="${empty dashboard.departments()}"><p class="dash-empty">Không có dữ liệu phân bổ.</p></c:when>
              <c:otherwise>
                <div class="${dashboard.departments().size() le 6 ? 'dash-donut-layout' : ''}">
                  <c:if test="${dashboard.departments().size() le 6}"><div class="dash-donut" data-center="${dashboard.total()}"><canvas data-chart="department" hidden role="img" aria-label="Biểu đồ phân bổ theo phòng ban"></canvas></div></c:if>
                  <ul class="dash-legend" id="department-data">
                    <c:forEach var="g" items="${dashboard.departments()}">
                      <c:url var="groupUrl" value="/admin/home"><c:param name="action" value="assets" /><c:param name="key" value="total" /><c:param name="departmentId" value="${g.id()}" /><c:param name="unassigned" value="${empty g.id() ? '1' : ''}" /></c:url>
                      <li data-count="${g.count()}">
                        <span class="dash-dot" aria-hidden="true"></span>
                        <span><a class="dash-group-label" href="<c:out value='${groupUrl}' />"><c:out value="${g.label()}" /></a><small><fmt:formatNumber value="${g.value()}" /> ₫</small></span>
                        <strong>${g.count()}</strong><span><fmt:formatNumber value="${g.percent()}" maxFractionDigits="1" />%</span>
                        <c:if test="${dashboard.departments().size() gt 6}"><progress value="${g.percent()}" max="100" aria-label="Tỷ lệ tài sản theo phòng ban"></progress></c:if>
                      </li>
                    </c:forEach>
                  </ul>
                </div>
              </c:otherwise>
            </c:choose>
          </section>
        </div>

        <div class="dash-grid dash-grid-bottom">
          <section class="dash-card dash-panel">
            <div class="dash-section-heading"><h2>Hoạt động gần đây</h2><a href="<c:out value='${filtered}' />&amp;action=activities">Xem tất cả <i class="bi bi-arrow-right" aria-hidden="true"></i></a></div>
            <c:set var="activityRows" value="${dashboard.recent()}" />
            <%@ include file="dashboard-activities.jspf" %>
          </section>
          <section class="dash-card dash-panel">
            <h2>Cần xử lý</h2>
            <ul class="dash-tasks">
              <c:forEach var="m" items="${dashboard.tasks()}">
                <li><a href="<c:out value='${filtered}' />&amp;action=${m.key() == 'inventory' ? 'inventory' : 'assets'}&amp;key=${m.key()}">
                  <i class="bi bi-${m.icon()}" aria-hidden="true"></i><span>${m.label()}</span><strong>${m.count()}</strong><i class="bi bi-chevron-right" aria-hidden="true"></i>
                </a></li>
              </c:forEach>
            </ul>
          </section>
        </div>
      </c:if>
    </c:otherwise>
  </c:choose>
</main>
<script src="<c:url value='/assets/js/dashboard.js' />" defer></script>
<%@ include file="footer.jsp" %>
