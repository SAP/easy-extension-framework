<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%> <%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn"%> <%@ taglib prefix="spring"
uri="http://www.springframework.org/tags"%> <%@ taglib prefix="form" uri="http://www.springframework.org/tags/form"%> <%@ taglib prefix="hac"
uri="/WEB-INF/custom.tld"%>

<%-- styling URLs --%>
<c:url var="eacss" value="/static/css/index.css" />
<c:url var="bundlejs" value="/static/bundle.js" />

<html>
  <head>
    <title>${pageTitle}</title>

    <script type="text/javascript" src="${jqDtjs}"></script>
    <link href="https://unpkg.com/@sap-theming/theming-base-content/content/Base/baseLib/sap_fiori_3/css_variables.css" rel="stylesheet" />
    <link href="https://unpkg.com/fundamental-styles@latest/dist/theming/sap_fiori_3.css" rel="stylesheet" />
    <link href="https://unpkg.com/fundamental-styles@latest/dist/fundamental-styles.css" rel="stylesheet" />
    <link id="contextPathHolder" data-contextPath="${pageContext.request.contextPath}"/>
    <link href="${eacss}" rel="stylesheet" />

    <script src="${bundlejs}"></script>
  </head>
  <body>
    <h1>Repositories</h1>
    <repo-tabs repoUrl="/easyhac/repositories"></repo-tabs>
  </body>
</html>
