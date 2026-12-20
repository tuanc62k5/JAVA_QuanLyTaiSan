<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

<c:set var="currentPath" value="${requestScope['jakarta.servlet.forward.servlet_path']}" />

<aside id="sidebar" class="sidebar">
  <ul class="sidebar-nav" id="sidebar-nav">

    <c:forEach var="m" items="${listAdminMenu}">
      <c:if test="${m.parentLevel == 0}">
        <c:set var="url" value="/${fn:toLowerCase(m.areaName)}/${fn:toLowerCase(m.controllerName)}" />
        
        <li class="nav-item">
          <a class="nav-link ${currentPath == url ? '' : 'collapsed'}" href="${pageContext.request.contextPath}${url}">
            <i class="${m.icon}"></i>
            <span>${m.itemName}</span>
          </a>
        </li>
      </c:if>
    </c:forEach>

  </ul>
</aside>