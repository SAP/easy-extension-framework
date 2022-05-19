# Backoffice action button and View Orders pop-up

This is a tutorial to create an action button in the backoffice that opens a pop-up that is rendered by Easy Backoffice SPA with dynamic content acquired through an Easy REST endpoint.

![Result](img/result.png)
 
It consists into the following development:
- Custom button and action in the backoffice
- The pop-up
- Pop-up data acquired through an Easy REST endpoint

## Step 1: Custom button

The button is represented by an action; the action, among other things, has an output socket and type:

```xml
<action-definition xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                   id="com.sap.cx.boosters.easy.easyspabackoffice.widgets.actions.ordersAction"
                   xsi:noNamespaceSchemaLocation="http://www.hybris.com/schema/cockpitng/action-definition.xsd">
    <sockets>
        <output id="currentCustomer" type="java.lang.Object"/>
    </sockets>
    <name>Orders</name>
    <description>Orders</description>
    <author>I536116</author>
    <version>1.0</version>
    <actionClassName>com.sap.cx.boosters.easy.easyspabackoffice.widgets.actions.OrdersAction</actionClassName>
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
            <y:action action-id="com.sap.cx.boosters.easy.easyspabackoffice.widgets.actions.ordersAction"
                      property="currentObject"/>
        </y:group>
    </y:actions>
</context>
```

When clicked, it sends the context data (the customer object) to its output (see `OrdersAction`):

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
        sourceWidgetId="STUB_com.sap.cx.boosters.easy.easyspabackoffice.widgets.actions.ordersAction"
        outputId="currentCustomer"
        targetWidgetId="orders"
        inputId="currentCustomer"/>
```

## Step 2: The pop-up

Similar to step 1, the pop-up needs a definition, a controller and an instance registration.

The definition:

```xml
<widget-definition id="com.sap.cx.boosters.easy.easyspabackoffice.widgets.orders"
                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                   xsi:noNamespaceSchemaLocation="http://www.hybris.com/schema/cockpitng/widget-definition.xsd">
    <name>Orders</name>
    <description>Orders</description>
    <defaultTitle>Orders</defaultTitle>
    <author>I536116</author>
    <version>0.1</version>
    <controller class="com.sap.cx.boosters.easy.easyspabackoffice.widgets.OrdersController"/>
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
public class OrdersController extends AbstractWidgetViewModel {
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
    <widget id="orders"
            widgetDefinitionId="com.sap.cx.boosters.easy.easyspabackoffice.widgets.orders"
            slotId="cockpitWidgetChildrenInvisible" title="Orders" template="true">
        <setting key="_width" type="String">500px</setting>
        <setting key="_height" type="String">auto</setting>
        <virtual-sockets/>
    </widget>
</widget-extension>
```

Lastly, for the iframe content to load, you need to update the Content Security Policy (CSP) for the backoffice so you do not have the error below.

![CSP Browser](img/content_security_policy_browser.png)

![CSP](img/content_security_policy.png)

To update the CSP, include this property in `easyspabackoffice/project.properties`:

```properties
backoffice.response.header.Content-Security-Policy=default-src 'self'; script-src 'self' 'unsafe-inline' 'unsafe-eval' blob:; connect-src 'self'; img-src * data:; style-src 'self' 'unsafe-inline'; font-src 'self'; frame-src * data: blob: localhost:

```

## Step 3: Easy REST endpoint

The final piece of the puzzle is the backend endpoint to provide the SPA with the requested data. This is implemented with the easy rest api; either through the backoffice UI, or via impex. 

### The script

```groovy
import de.hybris.platform.commerceservices.impersonation.ImpersonationContext
import de.hybris.platform.core.enums.OrderStatus
import com.sap.cx.boosters.easy.easyspabackoffice.data.OrdersData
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

  ordersData = new OrdersData()
  ordersData.setCustomerData(customerData)
  ordersData.setOrderDataList(orderDataList)

  response.body = new Gson().toJson(ordersData)
})

return response
```

### Potential issue

If any issue is faced in the Groovy script when fetching orders for a given customer, make sure your orders are correctly created and complete: I.E: contain a billing address, shipping address, a customer, order, order entries and a base store.

### Generic approach

This is of course very specific to our use case, but the general approach is:

- read the unique key for the resource from the parameters
- acquire the matching _model_ object from the services OR the _data_ from the facades (there are plenty of both in the platform extensions), but make sure that in the end you have a _data_ object (which can be serialized)
- if necessary, create a custom data object to hold all relevant pieces of information (`OrdersData` in our case)
- serialize the object into the response body (use `gson` or `jackson`)

Another thing to highlight is the use of `impersonationService`. While the script may work without it if invoked from the HAC scripting console, in our case it was necessary with the easy rest framework (it wouldn't know of the catalogs otherwise). The `ImpersonationContext` can be freely customized, but its default values proved sufficient for us.


## Setting CORS

There are various CORS configurations that’s required by the backend. The following are a few ways to resolve it [_Choose one_].

1. Using Backoffice at runtime:
   1. In the Administration Cockpit:
      On the left panel navigate to System->CORS Filter>CorsConfigurationProperty.
   2. Add the following configuration properties:
      ![cors](images/img/cors.png)

2. Using Impex  
The following ImpEx script has been setup to install the CORS filter configuration during initialisation and update:  
```
   INSERT_UPDATE CorsConfigurationProperty;key[unique=true];value;context[default=easyrest,unique=true] 
   ;allowedOrigins;* 
   ;allowedMethods;GET HEAD OPTIONS PATCH PUT POST DELETE 
   ;allowedHeaders;* 
   ;allowCredentials;true 
   ;exposedHeaders;x-anonymous-consents occ-personalization-id occ-personalization-time401 Unauthorized issue
```

