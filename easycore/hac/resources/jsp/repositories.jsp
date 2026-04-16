<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="hac" uri="/WEB-INF/custom.tld" %>
<%--
  ~ Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
  --%>

<!DOCTYPE html>
<html lang="en" xml:lang="en">
<head>
    <title><spring:message text="${pageTitle}"/></title>

    <script type="text/javascript" src='<spring:url value="/static/js/jquery.dataTables.min.js"/>'></script>
    <link href='<spring:url value="/static/css/css_variables.css"/>'rel='stylesheet'>
    <link href='<spring:url value="/static/css/sap_fiori_3.css"/>' rel='stylesheet'>
    <link href='<spring:url value="/static/css/fundamental-styles.css"/>' rel='stylesheet'>
    <link id="contextPathHolder" data-contextPath="${pageContext.request.contextPath}"/>
    <link href='<spring:url value="/static/css/index.css"/>' rel="stylesheet">

    <script src='<spring:url value="/static/bundle.js"/>'></script>

    <meta http-equiv="Content-Security-Policy" content="default-src 'self'; style-src 'self' 'unsafe-inline'; font-src 'self' https: data:; script-src 'self'; img-src 'self' https: data:;">

</head>
<body>
<div class="prepend-top span-17 colborder" id="content" data-firstFree="2">
    <button id="toggleSidebarButton">&gt;</button>
    <div class="marginLeft marginBottom">
        <h2>Repositories</h2>
        <repo-tabs></repo-tabs>
    </div>
</div>
<div class="span-6 last" id="sidebar">
    <div class="prepend-top" id="recent-reviews">
        <h3 class="caps">
            Page description
        </h3>
        <div class="box">
            <div class="quiet">
                This page provides the list of all Easy Repositories configured. Each repository lists all the easy extensions belonging to the repository with the following information.
                <br />
                <br />
                <ul>
                    <li><b>Thumbnail:</b> To identify the extension by its thumbnail.</li>
                    <li><b>Name:</b> Name of the Easy Extension.</li>
                    <li><b>Description:</b> Description of the Easy Extension.</li>
                    <li><b>Version:</b> Version of the installed Easy Extension.</li>
                    <li><b>Actions:</b> Actions to install, reinstall or uninstall the Easy Extension.</li>
                    <li><b>Status:</b> Status to display the status of the recent action performed on Easy Extension with option to see the logs.</li>
                </ul>
                <hr />
                <hac:note>
                    For more information please refer to the <a href="https://sap.github.io/easy-extension-framework/" target="_blank" rel="noopener">Easy Extension Framework</a> documentation.
                </hac:note>
            </div>
        </div>
    </div>
</div>
</body>
</html>
