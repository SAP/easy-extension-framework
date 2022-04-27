
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn"%>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags"%>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form"%>
<%@ taglib prefix="hac" uri="/WEB-INF/custom.tld"%>
<c:url var="redeployExtUrl" value="/easyhac/redeployExtns" />
<c:url var="redeployBeanUrl" value="/easyhac/redeployBeans" />
<c:url var="configUpdateUrl" value="/easyhac/configUpdate" />
<c:url var="validateUrl" value="/easyhac/validate" />
<c:url var="resultsUrl" value="/easyhac/results" />
<c:url var="eacss" value="/static/css/index.css"/>
<c:url var="eajs" value="/static/js/easyextensions.js"/>
<c:url var="jqDtjs" value="/static/js/jquery.dataTables.min.js"/>
<html>
<head>
<title>${pageTitle}</title>

<script type="text/javascript" src="${jqDtjs}"></script>
<link href="${eacss}" rel="stylesheet">
<link href='https://unpkg.com/@sap-theming/theming-base-content/content/Base/baseLib/sap_fiori_3/css_variables.css' rel='stylesheet'>
<link href='https://unpkg.com/fundamental-styles@latest/dist/theming/sap_fiori_3.css' rel='stylesheet'>
<link href='https://unpkg.com/fundamental-styles@latest/dist/fundamental-styles.css' rel='stylesheet'>

<script src="/static/bundle.js"></script>

</head>
<body>
	<easy-hac>
		<easy-repoform configUpdateUrl="${configUpdateUrl}" redeployBeanUrl="${redeployBeanUrl}" redeployExtUrl="${redeployExtUrl}" 
			validateUrl="${validateUrl}" csrfParam="${_csrf.parameterName}" csrf="${_csrf.token}" 
			inRepoUrl="${repoURL}" inRepoBranch="${repoBranch}" inRepoUsername="${userId}" inRepoPwd="${secret}"
			shouldStoreSecret="${shouldStoreSecret}"></easy-repoform>
		<easy-extensions resultsUrl="${resultsUrl}"></easy-extensions>
	</easy-hac>
<script type="text/javascript" src="${eajs}"></script>
</body>


</html>
