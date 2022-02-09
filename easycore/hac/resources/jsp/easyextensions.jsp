
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="hac" uri="/WEB-INF/custom.tld" %>

<c:url var="redeployExtUrl" value="/easyhac/redeployExtns"/>
<c:url var="redeployBeanUrl" value="/easyhac/redeployBeans"/>
<c:url var="configUpdateUrl" value="/easyhac/configUpdate"/>
<c:url var="resultsUrl" value="/easyhac/results"/>

<html>
<head>
	<title>${pageTitle}</title>

	<script type="text/javascript" src="<c:url value="/static/js/easyextensions.js"/>"></script>
	<script type="text/javascript" src="<c:url value="/static/js/jquery.dataTables.min.js"/>"></script>
		
</head>
	<body>
		<div class="prepend-top span-17 colborder" id="content">
		
			<div>		
				<div id="configProps" >
					<table id="Config-Params">
							<tr>
								<td><strong>Easy Extensions Repo URL :</strong></td>
								<td><input type="text" id="repoURL" value= "${repoURL}" style="width:400px; height:18px" /></td>
							</tr>
							<tr>
								<td><strong>Easy Extensions Repo Branch :</strong></td>
								<td><input type="text" id="repoBranch" value= "${repoBranch}" style="width:400px; height:18px" /></td>
							</tr>
							<tr>
								<td></td>
								<td>
									<div id="Config">
										<div id="ConfigUpdate" >
											<p><strong></strong> Click <strong>Update Configuration</strong> to connect to the Repo and deploy latest extensions &nbsp;
										</div>
										<button id="updateConfig-button" style="float:right" data-url="${configUpdateUrl}">Update Configuration</button>
									</div>
								</td>
							</tr>
					</table>
				</div>			
			</div>
		
			<div class="marginLeft">

				<div>
					
					<div id="listExt">
						<div id="configTableWrapper" style="margin-top: 10px;">
							<table id="Extn-List" style="width:100%" config-data-url="${resultsUrl}">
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
							<button id="redeployExtn-button" style="float:right" data-url="${redeployExtUrl}">Redeploy Extensions</button>
						</div>
						<div>
							<button id="redeployBean-button" style="float:right" data-url="${redeployBeanUrl}">Reload Beans</button>
						</div>

					</div>
				</div>
			
			</div>		
			
		</div>

	</body>

</html>

