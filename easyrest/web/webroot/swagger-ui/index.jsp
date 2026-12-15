<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
  ~ [y] hybris Platform
  ~
  ~ Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
  ~
  ~ This software is the confidential and proprietary information of SAP
  ~ ("Confidential Information"). You shall not disclose such Confidential
  ~ Information and shall use it only in accordance with the terms of the
  ~ license agreement you entered into with SAP.
  --%>

<!DOCTYPE html>
<html lang="en">
    <head>
        <meta charset="UTF-8">
        <title>Swagger UI</title>
        <link rel="stylesheet" type="text/css" href="swagger-ui.css" />
        <link rel="stylesheet" type="text/css" href="index.css" />
        <link rel="icon" type="image/png" href="favicon-32x32.png" sizes="32x32" />
        <link rel="icon" type="image/png" href="favicon-16x16.png" sizes="16x16" />
    </head>

    <body>
        <div id="swagger-ui"></div>
        <script src="swagger-ui-bundle.js" charset="UTF-8"> </script>
        <script src="swagger-ui-standalone-preset.js" charset="UTF-8"> </script>
        <script>let swaggerContext='<c:url value="/swagger"/>';</script>
        <script src="swagger-initializer.js" charset="UTF-8"> </script>
    </body>
</html>
