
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
<html>
<head>
<title>${pageTitle}</title>
<script type="text/javascript" src="<c:url value="/static/js/easyextensions.js"/>"></script>
<script type="text/javascript" src="<c:url value="/static/js/jquery.dataTables.min.js"/>"></script>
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
		<div class="fd-row">
			<div class="fd-col">
				<div id="listExt">
					<div id="configTableWrapper" style="margin-top: 10px;">
						<table id="Extn-List" style="width: 100%" config-data-url="${resultsUrl}">
							<thead>
								<tr>
									<th>Name</th>
									<th>Version</th>
									<th>Groovy</th>
								</tr>
							</thead>
						</table>
					</div>
				</div>
				<div id="Refresh">
					<div>
						
					</div>
					<div>
						
					</div>
				</div>
			</div>
		</div>
	</easy-hac>
</body>
</html>
