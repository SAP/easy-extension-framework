## Easy Backoffice perspective and JWT token

The extension provides an additional backoffice perspective which can be used to access Easy Backoffice SPA, it also manage the authentication using a JWT token.

## User Flow

When user logs into SAP Commerce Backoffice, the following actions are required to access the SPA:

-   Click on the dropdown perspective located at the top right of the page.
-   Click on the "Easy Backoffice" option. This would open Easy backoffice Perspective page.
-   An extra click is required to navigate to the SPA hence, click on the link "Click Here to Open Easy Backoffice"

The following Context and Sequence diagram will further illustrate the user journey of how Easy backoffice communicates with Easy backoffice SPA.

## Context Diagram

![](images/diagrams/widget-orders-context-diagram.png)

## Sequence Diagram

![](images/diagrams/widget-orders-sequence-diagram.png)

## Widget setup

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
