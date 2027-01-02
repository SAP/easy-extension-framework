# Easy REST

Easy REST extension enables developers to create REST API endpoints or incoming webhooks at runtime from the back-office without
build and deployment.

## Benefits

Easy REST extension provides the following benefits:

- Create and configure REST services at runtime from Backoffice
- Can be automatically imported by ImpEx files

## Features

Easy REST extension provides the following features:

- **REST service creation and configuration** - Creation and configuration of the REST services from Backoffice in a programmatic
  way using Spring beans
- **Query parameters or path parameters** - Supports both query string and path parameters to send parameters for GET requests
- **JSON or form URL encoded for POST requests** - Supports both JSON (application/json) and FORM (
  application/x-www-form-urlencoded) formats for create/update operations
- **CSRF** - Supports Cross-Site Request Forgery protection
- **Authentication with OAuth 2.0** - Supports two modes of OAuth 2.0: Client ID for application or password for user
- **Authentication with Basic Auth** - Supports basic authentication
- **Authentication with JWT** - Supports authentication with JSON Web Token
- **Request validation** - Validates the request on the service configuration and checks for the following errors (REST URL does
  not exist, Invalid HTTP method, Invalid data format and Permission denied)
- **Grouping** - You can group Easy REST services together into an Easy REST services group
- **Swagger dynamic API documentation** - Swagger is an Interface Description Language for describing REST APIs expressed using
  JSON. Swagger is used by Easy REST to generate automated Open API 3.0 documentation.
- **Caching** - Provide various methods to cache the response and set server and client cache
- **Export to ImpEx** - With a simple click from the Backoffice, you can export the Easy REST services definition

## Getting started

### Easy REST Service definition

Easy REST services can be configured from the backoffice or by ImpEx file.

![Easy REST general configuration](../../assets/images/easyrest-general-configuration.png)

Below is the data model of Easy Rest service.

| Attributes            | Comments                                                                                                                                                                                                                                                                                                     |
|-----------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Name                  | Should be unique                                                                                                                                                                                                                                                                                             |
| Path                  | Path to build the publicly accessible URL (endpoint) for HTTP requests with the following format `http(s)://xxxx/easyrest/<path>`. The path can include path parameters, i.e `testPathParamters/{firstname}/{lastname}`. Should be unique and well-formed.                                                   |
| Method                | HTTP Method such as GET/POST/PUT/PATCH/DELETE                                                                                                                                                                                                                                                                |
| Request format        | Services can accept requests in different formats such as JSON(application/json), XML (application/xml), FORM (application/x-www-form-urlencoded) of the request. Note that format only affects operations with a request body, such as POST, PUT and PATCH. It is ignored for bodiless operations like GET. |
| Response content-type | Services can return response in different formats such as TEXT (text/plain), JSON (application/json), JSON (application/xml), HTML (text/html)                                                                                                                                                               |
| Permission scope      | NONE (default), OAuth, Basic Auth, JWT                                                                                                                                                                                                                                                                            |
| Type                  | The Easy REST service endpoint type. The default is `EASY_REST`. Additional endpoint types can be provided by additional extensions (e.g. `EASY_REST_OCC` for [Easy REST OCC Service](easy-rest-occ.md)).                                                                                                   |

## Spring Controller Contract

Easy REST services are implemented as Spring beans that implement the `EasyRestServiceController` interface:

```java
public interface EasyRestServiceController {
    Map<String, Object> execute(Map<String, Object> ctx);
}
```

### Request context

The `ctx` map passed to `execute` contains the following keys:

| Key | Description |
|---|---|
| `path` | Path to the REST service: `http(s)://xxxx/easyrest/<path>` |
| `headers` | HTTP headers from the request |
| `parameters` | Query string parameters (GET) or URL-encoded data (POST/PUT/PATCH) |
| `parametersValues` | Same as `parameters` but values stored as String arrays |
| `pathParameters` | Path parameters extracted from the URL |
| `body` | JSON object for POST, PUT, PATCH request bodies |
| `files` | Uploaded file parts (multipart requests) |

### Response map

Return a `Map<String, Object>` with the following optional keys:

| Key | Default | Description |
|---|---|---|
| `responseCode` | `200` | HTTP response code |
| `headers` | _(none)_ | Response headers map |
| `body` | _(empty)_ | HTTP response body |
| `stream` | _(none)_ | Streaming response body (`InputStream`) |

```java
// Example controller (Java)
public class HelloController implements EasyRestServiceController {
    @Override
    public Map<String, Object> execute(Map<String, Object> ctx) {
        var response = new HashMap<String, Object>();
        response.put("responseCode", 200);
        response.put("body", "hello " + ((Map<?,?>)ctx.get("parameters")).get("firstname"));
        return response;
    }
}
```

## Error management

The framework validates requests based on the service configuration and checks for the following errors.

| Error | HTTP Response Code |
|---|---|
| Invalid data format | 400 Bad Request |
| Invalid HTTP method | 404 Not Found |
| Not authenticated | 401 Unauthorized |
| Permission denied | 403 Forbidden |
| Service not found | 404 Not Found |
| Exception in the controller | 500 Internal Server Error |

The answer for an exception has the fixed text `Internal server error`. The message of the exception and its stack trace are in the log only. If the caller needs a reason, catch the exception in your controller and return a text for it.

An XML body must not have a document type (`<!DOCTYPE`). It is answered with the status 400.

You can also return your own applicative error by setting `responseCode` to a non-2xx value in the response map returned by the controller.

## Swagger

Swagger is an Interface Description Language built around OpenAPI 3.0 for describing REST APIs expressed using JSON.

![Swagger configuration](../../assets/images/swagger-configuration.png)

Swagger is used by Easy REST to generate automated documentation. Swagger UI can be used to explore the generated documentation
and test services. By default, Swagger UI is available directly in the browser here: https://localhost:9002/easyrest/swagger-ui/.
On SAP Commerce Cloud (CCv2), we use Backoffice property ``ccv2.services.backoffice.url.0`` to build Swagger base URL.
This is possible to override the base URL by updating the property ``easyrest.swagger.baseUrl``.
Here is an example:

```
easyrest.swagger.baseUrl=https://api.c65i60w-esapjnew1-d7-public.model-t.cc.commerce.ondemand.com
```

![Swagger-ui](../../assets/images/swagger-ui.png)

By default, each Easy REST service is documented with basic information. Below are the attributes to enrich swagger documentation.

| Attribute            | Comments                                                                                                                                                                                                                                                                                                      | Example                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  |
|----------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Swagger Summary      | An optional short summary of the operation                                                                                                                                                                                                                                                                    |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| Swagger Description  | An optional longer description of the operation                                                                                                                                                                                                                                                               |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| Swagger parameters   | An optional entry in JSON format for describing parameters. See https://swagger.io/docs/specification/describing-responses/                                                                                                                                                                                   | ``` [      {          "in" : "query" ,          "name" : "firstname" ,          "description" : "Your firstname" ,          "required" : true ,          "type" : "string"      } ] ```                                                                                                                                                                                                                                                                                                                                                                  |
| Swagger request body | An optional entry in JSON format for describing body and form. See https://swagger.io/docs/specification/describing-request-body/ and https://github.com/OAI/OpenAPI-Specification/blob/main/versions/3.0.3.md#schemaObject. This is typically used with “create” and “update” operations (POST, PUT, PATCH). | ``` {     "content" :{        "application/json" :{           "schema" :{              "type" : "object" ,              "properties" :{                 "firstname" :{                    "description" : "Your first name" ,                    "type" : "string"                 },                 "lastname" :{                    "description" : "Your last name" ,                    "type" : "string"                 }              },              "required" :[                 "firstname"              ]           }        }     } }  ``` |
| Swagger responses    | An optional entry in JSON format for describing responses. See https://swagger.io/docs/specification/describing-responses/                                                                                                                                                                                    | ``` { "200":     {         "description" : "Hello message",         "content" : {             "text/plain" : {                 "schema" : {                     "type" : "string"                 }     } }  ```                                                                                                                                                                                                                                                                                                                                         |                                                                                             |

The OpenAPI definitions in JSON format is generated by an Easy REST service itself called 'swagger' and can be found
here: https://localhost:9002/easyrest/swagger.

## Security

### Whitelisting

On SAP Commerce Cloud, you can configure the whitelisting of the endpoint where you have deployed `easyrest` web application.

### Authentication Method

=== "None"
    No authentication required. Use for public endpoints or when authentication is handled externally.

    ```
    Scope: NONE
    ```

=== "OAuth 2.0"
    Supports two OAuth 2.0 flows — client credentials (application) or password (user).

    ```
    Scope: OAuth
    ```

=== "Basic Auth"
    HTTP Basic authentication with username and password.

    ```
    Scope: Basic_Auth
    ```

=== "JWT"
    JSON Web Token authentication. A token is only accepted while its user may sign in: not with **Login disabled**, and not after the deactivation date.

    ```
    Scope: JWT
    ```

    The tokens need a key pair of your own, see [Key for JSON Web Tokens](#key-for-json-web-tokens).

A service with one of these methods answers a call without a valid sign-in with the status 401. This is also true for the services of Easy REST OCC. For a service that guests may call, use `NONE`.

### Key for JSON Web Tokens

The framework signs the JSON Web Tokens with a private key and checks them with the public one. It comes with a key pair for local development. Everybody can read that one, so without a key pair of your own no tokens are made or accepted: a service with the method JWT answers with the status 401, and the Backoffice gives its users no token. One message in the log says so.

Make a key pair for each system:

```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out jwt-private.pem
openssl pkey -in jwt-private.pem -pubout -out jwt-public.pem
```

Put both files into the `resources` directory of an extension of your own, for example `resources/mykeys`, and set their paths in the classpath:

```properties
easycore.jwt.private.key=mykeys/jwt-private.pem
easycore.jwt.public.key=mykeys/jwt-public.pem
```

All nodes need the same files. Who has the private key can sign in as every user, so keep it out of public repositories. Tokens that were made with another key are not valid any more.

On a local computer, you can use the key of the framework with `easycore.jwt.shipped.key.allowed=true`.

### Size of a request

The body of a request can have 10 MB, a larger one gets the status 413. Change the limit in `local.properties`, in bytes. `0` means no limit.

```properties
easyrest.request.body.maxsize=10485760
```

### Allowed groups

A service group can name the user groups that may call its services (`allowedAuthorities`). Users in none of these groups get the status 403.

The groups need a user, so each service in such a service group needs an authentication method. A service with the method `NONE` in it is closed: all calls get the status 403.

### CORS

A browser asks for permission before it calls a service from a page of another site. Set the allowed sites for all services with the properties `corsfilter.easyrest.*`, or for one service group with its name in lower case:

```properties
corsfilter.easyrest-<service group>.allowedOrigins=https://shop.example.com
corsfilter.easyrest-<service group>.allowedMethods=GET POST
corsfilter.easyrest-<service group>.allowedHeaders=origin content-type accept authorization
```

The properties of the group replace those for all services, also for the first question of the browser (`OPTIONS`).

### CSRF

You can activate Cross-Site Request Forgery protection from Easy REST service configuration.

## Caching

=== "Client caching"
    Configure the **HTTP Cache-Control** and **Max-Age** header directives per service.

    ![Easy REST cache configuration](../../assets/images/easyrest-cache-configuration.png)

    **HTTP Cache-Control** accepts: `NO_CACHE`, `NO_STORE`, `Private`, `Public`

=== "Server caching"
    Set a time-to-live (TTL) in seconds. Set TTL to `-1` to disable server caching.

    An answer is stored for the user, the method, the path, all parameters, the body and the request headers `Accept`, `Accept-Language` and `Authorization`. If the answer of your service depends on something else, for example on the session or on another header, do not use server caching. Answers with a stream, answers to uploads and errors are not stored.

## Export to ImpEx

With a simple click from the Backoffice, you can export the Easy REST services definition:

- From your Easy REST service editor, you click on `Export` button

  ![Swagger configuration](../../assets/images/easy-rest-export1.png)

- From the export window, you can copy the generated ImpEx content into a file

  ![Swagger configuration](../../assets/images/easy-rest-export2.png)
