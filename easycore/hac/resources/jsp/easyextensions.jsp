
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="hac" uri="/WEB-INF/custom.tld" %>

<c:url var="redeployExtUrl" value="/easyresthac/redeployExtns"/>
<c:url var="redeployBeanUrl" value="/easyresthac/redeployBeans"/>
<c:url var="configUpdateUrl" value="/easyresthac/configUpdate"/>

<html>
<head>
	<title>${pageTitle}</title>
	<link rel="stylesheet" href="<c:url value="/static/css/table.css"/>" type="text/css" media="screen, projection" />
	<link rel="stylesheet" href="<c:url value="/static/css/onoff.css"/>" type="text/css" media="screen, projection" />
	<link rel="stylesheet" href="<c:url value="/static/css/config/config.css"/>" type="text/css" media="screen, projection" />

	<script type="text/javascript" src="<c:url value="/static/js/easyextensions.js"/>"></script>	
</head>
	<body>
		<div class="prepend-top span-17 colborder" id="content">
			<div class="marginLeft">

				<div>
					
					<div id="listExt">
						<div id="configTableWrapper" style="margin-top: 10px;">
							<table id="Extsn-List">
								<thead>
									<tr>
										<th>Name</th>
										<th>Version</th>
										<th>Groovy</th>
									</tr>
								</thead>	
							<c:forEach items="${easyExtensions}" var="ext">
									<tr>
										<td>${ext.name}</td>
										<td>${ext.version}</td>
										<td>${ext.init}</td>
									</tr>
							</c:forEach>
							</table>
						 </div>

					</div>

					<div id="Refresh">
					
						<div>
							<p><strong></strong> Click <strong>Refresh Extensions</strong> button to redeploy the latest extensions from Repo.</p>
							<button id="redeployExtn-button" style="float:right" data-url="${redeployExtUrl}" >Refresh Extensions</button>
						</div>
						<div>
							<p><strong></strong> Click <strong>Refresh Beans</strong> button to redeploy the latest beans from Repo.</p>
							<button id="redeployBean-button" style="float:right" data-url="${redeployBeanUrl}" >Refresh Beans</button>
						</div>

					</div>
				</div>
			
			</div>		
			
			<div>		
				<div id="configProps" >
					<table id="Config-Params">
							<tr>
								<td><strong>Easy Extensions Repo URL :</strong></td>
								<td><input type="text" id="repoURL" value= "${repoURL}" style="width:400px height:18px" /></td>
							</tr>
							<tr>
								<td><strong>Easy Extensions Repo Branch :</strong></td>
								<td><input type="text" id="repoBranch" value= "${repoBranch}" style="width:400px height:18px" /></td>
							</tr>
							<tr>
								<td></td>
								<td>
									<div id="Config">
										<div id="ConfigUpdate" >
											<p><strong></strong> Click <strong>Update Configuration</strong> to update the config params &nbsp;
										</div>
										<button id="updateConfig-button" style="float:right" data-url="${configUpdateUrl}">Update Configuration</button>
									</div>
								</td>
							</tr>
					</table>
				</div>			
			</div>
		</div>

	</body>

</html>

