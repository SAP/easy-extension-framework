# Installation
See [Dev setup of Easy Backoffice](./docs/INSTALL.md).

# Reference implementation
Here we document the integration between SAP Commerce Backoffice and Easy Backoffice SPA:  
- [Easy Backoffice Perspective](./docs/EASY_BACKOFFICE_PERSPECTIVE.md)
- [Backoffice action button and View Orders pop-up](./docs/ORDERS.md)
- [Dynamic side navigation](./docs/SIDENAV.md)

# User Roles
The extension allows roles for two kind of users:
- Easy SPA Backoffice Role - For the users who access the SPA backoffice Only
- Easy SPA Backoffice Admin Role - For the users who require access to standard backoffice as well as SPA backoffice and switch the perspectives between the Administration and Easy backoffice
- The roles are defeined in `essentialdata_userroles.impex`
  ```impex
  INSERT_UPDATE BackofficeRole;uid[unique=true];name;locName[lang=en];authorities
  ;easyspabackofficerole;Easy SPA Backoffice Role;Easy SPA Backoffice Role;easyspabackofficerole
  ;easyspabackofficeadminrole;Easy SPA Backoffice Admin Role;Easy SPA Backoffice Role;easyspabackofficeadminrole

  INSERT_UPDATE UserGroup;uid[unique=true];name;locName;groups(uid)
  ;easyspabackofficegroup;Easy SPA Backoffice Group;Easy SPA Backoffice Group;employeegroup,easyspabackofficerole
  ;easyspabackofficeadmingroup;Easy SPA Backoffice Admin Group;Easy SPA Backoffice Admin Group;easyspabackofficeadminrole
  ```
# How-to Documents
We also show few how-to of customization of Easy Backoffice SPA and integration with Easy REST: 
- [Dynamic side navigation](./docs/SIDENAV.md)
- [Search widget](./docs/SEARCH.md)
- [Configurable search widget](./docs/DYNAMIC_SEARCH.md)
