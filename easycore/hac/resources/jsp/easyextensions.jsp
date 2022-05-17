
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn"%>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags"%>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form"%>
<%@ taglib prefix="hac" uri="/WEB-INF/custom.tld"%>
<c:url var="redeployExtUrl" value="/easyhac/redeployExtns" />
<c:url var="configUpdateUrl" value="/easyhac/configUpdate" />
<c:url var="resultsUrl" value="/easyhac/results" />
<c:url var="eacss" value="/static/css/index.css"/>
<c:url var="eajs" value="/static/js/easyextensions.js"/>
<c:url var="bundlejs" value="/static/bundle.js"/>
<c:url var="jqDtjs" value="/static/js/jquery.dataTables.min.js"/>
<c:url var="repoUrl" value="/easyhac/repositories" />
<html>
<head>
<title>${pageTitle}</title>

<script type="text/javascript" src="${jqDtjs}"></script>
<link href='https://unpkg.com/@sap-theming/theming-base-content/content/Base/baseLib/sap_fiori_3/css_variables.css' rel='stylesheet'>
<link href='https://unpkg.com/fundamental-styles@latest/dist/theming/sap_fiori_3.css' rel='stylesheet'>
<link href='https://unpkg.com/fundamental-styles@latest/dist/fundamental-styles.css' rel='stylesheet'>

<link href="${eacss}" rel="stylesheet">

<script src="${bundlejs}"></script>

</head>
<body>
	<easy-hac>
		<easy-repoform configUpdateUrl="${configUpdateUrl}" redeployExtUrl="${redeployExtUrl}" 
			csrfParam="${_csrf.parameterName}" csrf="${_csrf.token}" 
			inRepoUrl="${repoURL}" inRepoBranch="${repoBranch}" inRepoUsername="${userId}" inRepoPwd="${secret}"></easy-repoform>
		<easy-extensions resultsUrl="${resultsUrl}"></easy-extensions>
		<repo-tabs repoUrl="${repoUrl}"></repo-tabs>
	</easy-hac>
<script type="text/javascript" src="${eajs}"></script>
</body>


</html>
