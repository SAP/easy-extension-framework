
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
<c:url var="eacss" value="/static/css/easyextensions.css"/>
<html>
<head>
<title>${pageTitle}</title>
<script type="text/javascript" src="<c:url value="/static/js/easyextensions.js"/>"></script>
<script type="text/javascript" src="<c:url value="/static/js/jquery.dataTables.min.js"/>"></script>
<link href="${eacss}" rel="stylesheet">
<link href='https://unpkg.com/@sap-theming/theming-base-content/content/Base/baseLib/sap_fiori_3/css_variables.css' rel='stylesheet'>
<link href='https://unpkg.com/fundamental-styles@latest/dist/theming/sap_fiori_3.css' rel='stylesheet'>
<link href='https://unpkg.com/fundamental-styles@latest/dist/fundamental-styles.css' rel='stylesheet'>
</head>
<body>
	<div class="prepend-top fd-container" id="content">
		<div class="fd-row">
			<div class="fd-col fd-col--12 fd-col-md--6 fd-col-lg--6" id="configProps">
				<form id="gitDetails" action="${configUpdateUrl}" redeploy-bean-url="${redeployBeanUrl}" redeploy-ext-url="${redeployExtUrl}" method="POST">
					<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
					<div class="fd-form-item">
						<label class="fd-form-label" for="repoURL">Repo URL</label>
						<input class="fd-input" type="text" id="repoURL" name="repoURL" value="${repoURL}" placeholder="Git repository URL">

						<label class="fd-form-label" for="repoBranch">Repo Branch</label>
						<input class="fd-input" type="text" id="repoBranch" name="repoBranch" value="${repoBranch}"  placeholder="Git branch">
						
						<fieldset class="fd-fieldset">
							<legend class="fd-fieldset__legend">Authentication</legend>
  							<div class="fd-form-group">
	    						<div class="fd-form-item">
      								<input type="checkbox" class="fd-checkbox" id="add-authentication" name="add-authentication">
	      								<label class="fd-checkbox__label" for="add-authentication">
        									<div class="fd-checkbox__label-container">
          										<span class="fd-checkbox__text">Add user/password authentication</span>
        									</div>
      									</label>
    							</div>

								<div class="fd-form-item">
									<label class="fd-form-label" for="userId">User name (optional)</label>
									<input class="fd-input" type="text" id="userId" name="userId" value="${userId}" placeholder="User name" disabled>
								</div>

								<div class="fd-form-item">
									<label class="fd-form-label" for="secret">Secret (optional)</label>
									<input class="fd-input" type="password" id="secret" name="secret" value="${secret}" placeholder="Secret / password" disabled>
								</div>
							</div>
						</fieldset>
					</div>
				</form>
			</div>
		</div>
		<div class="fd-row">
			<div class="fd-col">
				<div class="prepend-top">Click <strong>Update Configuration</strong> to connect to the Repo and deploy latest extensions</div>
				<c:if test="${!shouldStoreSecret}">
				<div class="fd-message-strip fd-message-strip--warning fd-message-strip--dismissible" role="alert" id="fwYq4606">
  					<p class="fd-message-strip__text">
    					System property is set to not store password in-memory configuration map, but use it every time from input field above. To change "easy.repository.secret.store" to <strong>true</strong>.
  					</p>
					<button class="fd-button fd-button--transparent fd-button--compact fd-message-strip__close" aria-controls="fwYq4606" aria-label="Close">
						<i class="sap-icon--decline"></i>
					</button>
				</div>
				</c:if>
			</div>
		</div>
		<div class="fd-row">
			<div class="prepend-top append-bottom fd-col">
				<button class="fd-button fd-button--negative fd-button--toggled" id="validate-button" data-url="${validateUrl}">
					<span class="fn-button__text">Validate</span>
					<span class="sap-icon icon-refresh"></span>
				</button>
				<button class="fd-button fd-button--emphasized" id="updateConfig-button" data-url="${configUpdateUrl}">Update Configuration</button>
				<button class="fd-button fd-button--emphasized" id="redeployBean-button" data-url="${redeployBeanUrl}">Reload Beans</button>
				<button class="fd-button fd-button--emphasized" id="redeployExtn-button" data-url="${redeployExtUrl}">Redeploy Extensions</button>
			</div>
		</div>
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
	</div>
</body>
</html>
