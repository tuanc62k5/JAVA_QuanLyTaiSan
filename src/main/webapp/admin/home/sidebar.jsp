<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

<aside id="sidebar" class="sidebar">
  <ul class="sidebar-nav" id="sidebar-nav">

    <c:forEach var="m" items="${listAdminMenu}">
      <c:if test="${m.parentLevel == 0}">
        <li class="nav-item">
          <c:set var="url" value="/${fn:toLowerCase(m.areaName)}/${fn:toLowerCase(m.controllerName)}" />
          
          <a class="nav-link collapsed" href="${pageContext.request.contextPath}${url}">
            <i class="${m.icon}"></i>
            <span>${m.itemName}</span>
          </a>
        </li>
      </c:if>
    </c:forEach>

  </ul>
</aside>