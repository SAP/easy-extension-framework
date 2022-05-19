## Easy Backoffice perspective and JWT token

The extension provides an additional backoffice perspective which can be used to access Easy Backoffice SPA, it also manage the authentication using a JWT token.

For this, we'll need 3 things:

- the widget definition, under `backoffice/resources`, which contains
  the xml definition, the `zul` template for the view itself, labels,
  css, ..

  ```xml
   <widget-definition xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
     xsi:noNamespaceSchemaLocation="http://www.hybris.com/schema/cockpitng/widget-definition.xsd"
     id="com.sap.cx.boosters.easy.easyspabackoffice.widgets.easyspabackofficewidget">
     <name>easyspabackoffice Sample Widget</name>
     <description>easyspabackoffice Sample Widget</description>
     <defaultTitle>easyspabackoffice Sample Widget</defaultTitle>
     <author>Extgen</author>
     <version>1.0</version>
     <view src="easyspabackofficewidget.zul" />
     <keywords>
       <keyword>easyspabackoffice</keyword>
     </keywords>
     <controller class="com.sap.cx.boosters.easy.easyspabackoffice.widgets.EasyspabackofficeController" />
   </widget-definition>
  ```

- the widget controller, referenced by the definition, defined within
  `backoffice/src` (see `EasyspabackofficeController`), used to relay the SPA url and the jwt token
- the declaration of the actual widget instance, in
  `easyspabackoffice-backoffice-widgets.xml`
  ```xml
   <widget-extension widgetId="backofficeMainSlot">
       <widget id="easyspabackoffice-perspective"
               widgetDefinitionId="com.sap.cx.boosters.easy.easyspabackoffice.widgets.easyspabackofficewidget"
               template="false" slotId="perspectives" title="Easy Backoffice">
           <setting key="perspectiveImageUrl" value="/cng/images/perspective.png"
                   type="String"/>
       </widget>
   </widget-extension>
  ```
