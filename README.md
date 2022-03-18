# easybackoffice

Add **easyspabackoffice** extension to **localextensions.xml** and copy the content of 'customize' directory to 'config' directory of SAP Commerce installation.  


## easyspabackoffice

**project.properties** contains the following properties.
```
easy.backoffice.jwt.private.key=easyspabackoffice/jwt/test/rsa-private.pem
easy.backoffice.jwt.public.key=easyspabackoffice/jwt/test/rsa-public.pem
easy.backoffice.jwt.token.expiry= 86400
easyspabackoffice.url=http://localhost:4200/login
```
Public-private key pair is used to create the jwt token.
Token expiry is set to 24 hrs by default.
***easyspabackoffice.url*** is the URL for the SPA front-end.  


### Backoffice Authentication
**ant customize** must be run after copying the **customize** directory into the **config** directory for SAP Commerce installation.
Customized **backoffice-spring-security.xml** replaces default authentication handlers with **Easyspabackoffice** handlers.

Upon successful login through the OOTB backoffice, a jwt token will be created and put on the session context.  And when the user clicks on the new perspective the jwt token will be attached to the URL for the SPA front-end.  SPA front-end will store the jwt token in the browser's local storage and use it for subsequent easyrest calls.

Currently, the issued jwt token is not invalidated upon successful logout.  Once a jwt token is issued, it is valid for 24 hours after which the user must log in again.  For logout support, jwt token can be stored as a cookie but this requires the SPA application and SAP Commerce backend to share the same domain.  
