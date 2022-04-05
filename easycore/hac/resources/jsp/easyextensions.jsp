
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn"%>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags"%>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form"%>
<%@ taglib prefix="hac" uri="/WEB-INF/custom.tld"%>
<c:url var="redeployExtUrl" value="/easyhac/redeployExtns" />
<c:url var="redeployBeanUrl" value="/easyhac/redeployBeans" />
<c:url var="configUpdateUrl" value="/easyhac/configUpdate" />
<c:url var="resultsUrl" value="/easyhac/results" />
<html>
<head>
<title>${pageTitle}</title>
<script type="text/javascript" src="<c:url value="/static/js/easyextensions.js"/>"></script>
<script type="text/javascript" src="<c:url value="/static/js/jquery.dataTables.min.js"/>"></script>
<link href="<c:url value="/static/css/easyextensions.css"/>" rel="stylesheet">
<link href='https://unpkg.com/fundamental-styles@latest/dist/fundamental-styles.css' rel='stylesheet'>
</head>
<body>
	<div class="prepend-top span-17 colborder" id="content">
		<div>
			<div id="configProps">
				<form id="gitDetails" action="${configUpdateUrl}" method="POST">
				<table id="Config-Params">
					<tr>
						<td><strong>Repo URL:</strong></td>
						<td><input type="text" id="repoURL" value="${repoURL}" /></td>
					</tr>
					<tr>
						<td><strong>Repo Branch:</strong></td>
						<td><input type="text" id="repoBranch" value="${repoBranch}" /></td>
					</tr>
					<tr>
						<td><strong>User name (optional):</strong></td>
						<td><input type="text" id="userId" value="${userId}" /></td>
					</tr>
					<tr>
						<td><strong>Secret (optional):</strong></td>
						<td><input type="password" id="secret" value="${secret}" /></td>
					</tr>
				</table>
				</form>
			</div>
			<div>
				<div id="Config">Click <strong>Update Configuration</strong> to connect to the Repo and deploy latest extensions</div>
				<div>
					<button id="updateConfig-button" data-url="${configUpdateUrl}">Update Configuration</button>
				</div>
			</div>
		</div>
		<div class="marginLeft">
			<div>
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
						<button id="redeployBean-button" style="float: right" data-url="${redeployBeanUrl}">Reload Beans</button>
					</div>
					<div>
						<button id="redeployExtn-button" style="float: right" data-url="${redeployExtUrl}">Redeploy Extensions</button>
					</div>
				</div>
			</div>
		</div>
	</div>
</body>
</html>
