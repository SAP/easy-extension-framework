<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="hac" uri="/WEB-INF/custom.tld" %>
<%--
  ~ Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
  --%>

<html>
<head>
    <title><spring:message text="${pageTitle}"/></title>

    <script type="text/javascript" src='<spring:url value="/static/js/jquery.dataTables.min.js"/>'></script>
    <link href='https://unpkg.com/@sap-theming/theming-base-content/content/Base/baseLib/sap_fiori_3/css_variables.css'
          rel='stylesheet'>
    <link href='https://unpkg.com/fundamental-styles@latest/dist/theming/sap_fiori_3.css' rel='stylesheet'>
    <link href='https://unpkg.com/fundamental-styles@latest/dist/fundamental-styles.css' rel='stylesheet'>
    <link id="contextPathHolder" data-contextPath="${pageContext.request.contextPath}"/>
    <link href='<spring:url value="/static/css/index.css"/>' rel="stylesheet">

    <script src='<spring:url value="/static/bundle.js"/>'></script>

</head>
<body>
<div class="prepend-top span-17 colborder" id="content" data-firstFree="2">
    <button id="toggleSidebarButton">&gt;</button>
    <div class="marginLeft marginBottom">
        <h2>Repositories</h2>
        <repo-tabs repoUrl="/easyhac/repositories"></repo-tabs>
    </div>
</div>
</body>
</html>
