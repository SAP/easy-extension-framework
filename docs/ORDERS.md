# Orders use case

The purpose of the extension is to:

- provide an additional backoffice perspective, which can be used to access / authenticate the SPA
- provide a custom button which shows arbitrary data in a popup (in our case,
  a list of orders for a given customer)

For authentication, we used JWT tokens. The data for the popup is acquired through an easyrest endpoint.

## Step 1: Easy Backoffice perspective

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

## Step 2: Custom button

The button is represented by an action; the action, among other things, has an output socket and type:

```xml
<action-definition xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                   id="com.sap.cx.boosters.easy.easyspabackoffice.widgets.actions.archivedOrdersAction"
                   xsi:noNamespaceSchemaLocation="http://www.hybris.com/schema/cockpitng/action-definition.xsd">
    <sockets>
        <output id="currentCustomer" type="java.lang.Object"/>
    </sockets>
    <name>Archived Orders</name>
    <description>Archived orders</description>
    <author>I536116</author>
    <version>1.0</version>
    <actionClassName>com.sap.cx.boosters.easy.easyspabackoffice.widgets.actions.ArchivedOrdersAction</actionClassName>
    <inputType>java.lang.Object</inputType>
    <outputType>java.lang.Object</outputType>
</action-definition>
```

The action has to be registered in `easyspabackoffice-backoffice-config.xml`:

```xml
<context merge-by="type" component="editorareaactions" type="Customer">
    <y:actions xmlns:y="http://www.hybris.com/cockpit/config/hybris">
        <y:group qualifier="common">
            <y:label>actiongroup.common</y:label>
            <y:action action-id="com.sap.cx.boosters.easy.easyspabackoffice.widgets.actions.archivedOrdersAction"
                      property="currentObject"/>
        </y:group>
    </y:actions>
</context>
```

When clicked, it sends the context data (the customer object) to its output (see `ArchivedOrdersAction`):

```java
public ActionResult<Object> perform(ActionContext<Object> ctx) {
    Object contextData = ctx.getData();
    if (contextData == null) {
        return new ActionResult<>(ActionResult.ERROR);
    }

    this.sendOutput(SOCKET_OUT_CURRENT_CUSTOMER, contextData);
    return new ActionResult<>("success");
}
```

For this to work, the widget definition for the popup needs to declare an input of the same type, and a widget connection has to be established in
`easyspabackoffice-backoffice-widgets.xml`:

```xml
<widget-connection
        sourceWidgetId="STUB_com.sap.cx.boosters.easy.easyspabackoffice.widgets.actions.archivedOrdersAction"
        outputId="currentCustomer"
        targetWidgetId="archivedOrders"
        inputId="currentCustomer"/>
```

## Step 3: The popup

Similar to step 1, the popup needs a definition, a controller, and an instance registration.

The definition:

```xml
<widget-definition id="com.sap.cx.boosters.easy.easyspabackoffice.widgets.archivedOrders"
                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                   xsi:noNamespaceSchemaLocation="http://www.hybris.com/schema/cockpitng/widget-definition.xsd">
    <name>Archived Orders</name>
    <description>Archived Orders</description>
    <defaultTitle>Archived Orders</defaultTitle>
    <author>I536116</author>
    <version>0.1</version>
    <controller class="com.sap.cx.boosters.easy.easyspabackoffice.widgets.ArchivedOrdersController"/>
    <sockets>
        <input id="currentCustomer" type="java.lang.Object"/>
    </sockets>
</widget-definition>
```

Notice the input socket - this is receiving end of the socket connection.

The `zul` template is rather simple:

```xml
<widget xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
        xsi:noNamespaceSchemaLocation="http://www.zkoss.org/2005/zul">
    <iframe src="@bind(vm.iframeSrc)" width="100%" height="100%">
    </iframe>
</widget>
```

This simply defines an `iframe`, the source of which is acquired from the controller:

```java
public class ArchivedOrdersController extends AbstractWidgetViewModel {
    private String iframeSrc;

    public String getIframeSrc() {
        return iframeSrc;
    }

    @SocketEvent(socketId = "currentCustomer")
    public void setIframeSrc(final Object customerObject) {
        this.iframeSrc = String.format(
                "%s/minified/orders/%s",
                Config.getParameter("easyspabackoffice.url"),
                (((CustomerModel) customerObject)).getUid());
        BindUtils.postNotifyChange(null, null, this, "iframeSrc");
    }
}
```

The `SocketEvent` annotation registers a handler for the `currentCustomer` socket. The handler then assembles a source url for the iframe, which contains the customer uid, then notifies the frontend of the changed property.

As with the perspective button, the widget has to be instantiated in `easyspabackoffice-backoffice-widgets.xml`:

```xml
<widget-extension widgetId="mainSlot">
    <widget id="archivedOrders"
            widgetDefinitionId="com.sap.cx.boosters.easy.easyspabackoffice.widgets.archivedOrders"
            slotId="cockpitWidgetChildrenInvisible" title="Archived Orders" template="true">
        <setting key="_width" type="String">500px</setting>
        <setting key="_height" type="String">auto</setting>
        <virtual-sockets/>
    </widget>
</widget-extension>
```

Lastly, for the iframe content to load, you need to update the CSP for the backoffice. Include these in your `local.properties`:

```properties
backoffice.response.header.Content-Security-Policy=default-src 'self'; script-src 'self' 'unsafe-inline' 'unsafe-eval' blob:; connect-src 'self'; img-src * data:; style-src 'self' 'unsafe-inline'; font-src 'self'; frame-src * data: blob: localhost:

```

## Step 4: Easyrest endpoint

The final piece of the puzzle is the backend endpoint to provide the SPA with the requested data. This is implemented with the easy rest api; either through the backoffice UI, or via impex. The script:

```groovy
import de.hybris.platform.commerceservices.impersonation.ImpersonationContext
import de.hybris.platform.core.enums.OrderStatus
import com.sap.cx.boosters.easy.easyspabackoffice.data.ArchivedOrdersData
import java.util.stream.Collectors
import com.google.gson.Gson

impersonationService.executeInContext(new ImpersonationContext(), {
  customerUID = parameters.customerUID
  customerModel = userService.getUserForUID(customerUID)

  customerData = customerFacade.getUserForUID(customerUID)
  customerData.setDefaultBillingAddress(addressConverter.convert(customerModel.getDefaultPaymentAddress()))
  customerData.setDefaultShippingAddress(addressConverter.convert(customerModel.getDefaultShipmentAddress()))

  orderDataList = customerAccountService.getOrderList(
      customerModel,
      baseStoreService.getBaseStoreForUid('base store 1'),
      [] as OrderStatus[])
      .stream()
      .map({orderConverter.convert(it)})
      .collect(Collectors.toList())

  archivedOrdersData = new ArchivedOrdersData()
  archivedOrdersData.setCustomerData(customerData)
  archivedOrdersData.setOrderDataList(orderDataList)

  response.body = new Gson().toJson(archivedOrdersData)
})

return response
```

This is of course very specific to our use case, but the general approach is:

- read the unique key for the resource from the parameters
- acquire the matching _model_ object from the services OR the _data_ from the facades (there are plenty of both in the platform extensions), but make sure that in the end you have a _data_ object (which can be serialized)
- if necessary, create a custom data object to hold all relevant pieces of information (`ArchivedOrdersData` in our case)
- serialize the object into the response body (use `gson` or `jackson`)

Another thing to highlight is the use of `impersonationService`. While the script may work without it if invoked from the HAC scripting console, in our case it was necessary with the easy rest framework (it wouldn't know of the catalogs otherwise). The `ImpersonationContext` can be freely customized, but its default values proved sufficient for us.

## Result

![Result](img/result.png)

## Potential Issues

If the iframe fails to load the SPA URL due to `default-src` policy, add the following configuration to your `local.properties` file:

```
backoffice.response.header.Content-Security-Policy=default-src 'self'; script-src 'self' 'unsafe-inline' 'unsafe-eval' blob:; connect-src 'self'; img-src * data:; style-src 'self' 'unsafe-inline'; font-src 'self'; frame-src * data: blob: localhost:
```
