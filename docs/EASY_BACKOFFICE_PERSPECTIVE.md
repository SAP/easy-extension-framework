## Easy Backoffice perspective and JWT token

The extension provides an additional backoffice perspective which can be used to access Easy Backoffice SPA, it also manages the authentication using a JWT token.

## User Roles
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

## User Flow

When user logs into SAP Commerce Backoffice, the following actions are required to access the Easy Backoffice SPA:

-   Click on the dropdown perspective located at the top right of the page.
-   Click on the "Easy Backoffice" option. This would open Easy backoffice Perspective page.
-   An extra click is required to navigate to the SPA hence, click on the link "Click Here to Open Easy Backoffice"

The following Context and Sequence diagram will further illustrate the user journey of how Easy backoffice communicates with Easy backoffice SPA.

## Context Diagram

![](img/widget-orders-context-diagram.png)

## Sequence Diagram

![](img/widget-orders-sequence-diagram.png)

## Widget setup

For this, we'll need 3 things:

- the widget definition, under `backoffice/resources`, which contains
  the xml definition, the `zul` template for the view itself, labels,
  css, ..

  ```xml
   <widget-definition xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
     xsi:noNamespaceSchemaLocation="http://www.hybris.com/schema/cockpitng/widget-definition.xsd"
     id="com.sap.cx.boosters.easy.easybackoffice.widgets.easybackofficewidget">
     <name>easybackoffice Sample Widget</name>
     <description>easybackoffice Sample Widget</description>
     <defaultTitle>easybackoffice Sample Widget</defaultTitle>
     <author>Extgen</author>
     <version>1.0</version>
     <view src="easybackofficewidget.zul" />
     <keywords>
       <keyword>easybackoffice</keyword>
     </keywords>
     <controller class="com.sap.cx.boosters.easy.easybackoffice.widgets.EasybackofficeController" />
   </widget-definition>
  ```

- the widget controller, referenced by the definition, defined within
  `backoffice/src` (see `EasybackofficeController`), used to relay the SPA url and the jwt token
- the declaration of the actual widget instance, in
  `easybackoffice-backoffice-widgets.xml`
  ```xml
   <widget-extension widgetId="backofficeMainSlot">
       <widget id="easybackoffice-perspective"
               widgetDefinitionId="com.sap.cx.boosters.easy.easybackoffice.widgets.easybackofficewidget"
               template="false" slotId="perspectives" title="Easy Backoffice" access="easyspabackofficerole,easyspabackofficeadminrole">
           <setting key="perspectiveImageUrl" value="/cng/images/perspective.png"
                   type="String"/>
       </widget>
   </widget-extension>
  ```
  
## Perspective switcher
- the user role base perspective switcher is configured in `easybackoffice-backoffice-config.xml` 
  ```xml
    <context component="perspective-view-switcher" principal="easyspabackofficerole">
        <vs:view-switcher xmlns:vs="http://www.hybris.com/cockpitng/config/viewSwitcher">
            <vs:authority name="easyspabackofficerole">
                <vs:view id="easybackoffice-perspective"/>
            </vs:authority>
        </vs:view-switcher>
    </context>

    <context component="perspective-view-switcher" principal="easyspabackofficeadminrole">
        <vs:view-switcher xmlns:vs="http://www.hybris.com/cockpitng/config/viewSwitcher">
            <vs:authority name="easyspabackofficeadminrole">
                <vs:view id="easybackoffice-perspective"/>
                <vs:view id="hmc2"/>
            </vs:authority>
        </vs:view-switcher>
    </context>
  ```

## JWT token

### JWT token encoding

See `EasyBackofficeResetConfigurationAuthenticationSuccessHandler.createBackofficeToken()`.

```java
   private String createBackofficeToken() {
        final String privateKeyPath = configurationService.getConfiguration().getString("easy.backoffice.jwt.private.key", "");
        final String publicKeyPath = configurationService.getConfiguration().getString("easy.backoffice.jwt.public.key", "");
        final String algorithm = configurationService.getConfiguration().getString("easy.core.jwt.algorithm", "RSA");
        final int expirySeconds = configurationService.getConfiguration().getInt("easy.backoffice.jwt.token.expiry", 86400);

        try {
            final PrivateKey priKey = PemUtils.readPrivateKeyFromFile(privateKeyPath, algorithm);
            final PublicKey pubKey = PemUtils.readPublicKeyFromFile(publicKeyPath, algorithm);
            if (priKey != null && pubKey != null) {
                final Algorithm rsa512 = Algorithm.RSA512((RSAPublicKey) pubKey, (RSAPrivateKey) priKey);
                final JWTCreator.Builder builder = JWT.create().withIssuer("easy");
                for (final Map.Entry<String, String> claim : getUserClaims((EmployeeModel) userService.getCurrentUser()).entrySet()) {
                    builder.withClaim(claim.getKey(), claim.getValue());
                }
                builder.withIssuedAt(Calendar.getInstance().getTime());
                final Date now = new Date();
                final Calendar c = Calendar.getInstance();
                c.setTime(now);
                c.add(Calendar.SECOND, expirySeconds);
                builder.withExpiresAt(c.getTime());

                return builder.sign(rsa512);
            }
        } catch (final JWTCreationException | IOException exception) {
            LOG.error("Invalid Signing configuration / Couldn't convert Claims.", exception);
        }
        return null;
    }
```

### Authentication and JWT token decoding

An Easy REST endpoint manages the check of the JWT token, see `/easyrest/easybackofficeauth` service with:
- Method: `GET`
- Authentication Method: `JWT` 
- Request Format: `JSON`
- Script: `return response`

The decoding of the token is managed by `src/com/sap/cx/boosters/easyrest/security/util/JwtUtil.java`.
The `getDecodedToken` method will have the following line: `final JWTVerifier verifier = JWT.require(rsa512).withIssuer(“easy”).build();`
