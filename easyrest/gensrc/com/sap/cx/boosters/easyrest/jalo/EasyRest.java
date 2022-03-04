/*
 * ----------------------------------------------------------------
 * --- WARNING: THIS FILE IS GENERATED AND WILL BE OVERWRITTEN! ---
 * --- Generated at Mar 4, 2022, 3:24:11 PM                     ---
 * ----------------------------------------------------------------
 */
package com.sap.cx.boosters.easyrest.jalo;

import de.hybris.platform.directpersistence.annotation.SLDSafe;
import de.hybris.platform.jalo.GenericItem;
import de.hybris.platform.jalo.Item.AttributeMode;
import de.hybris.platform.jalo.SessionContext;
import de.hybris.platform.jalo.enumeration.EnumerationValue;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Generated class for type EasyRest.
 */
@SLDSafe
@SuppressWarnings({"unused","cast"})
public class EasyRest extends GenericItem
{
	/** Qualifier of the <code>EasyRest.Name</code> attribute **/
	public static final String NAME = "Name";
	/** Qualifier of the <code>EasyRest.Path</code> attribute **/
	public static final String PATH = "Path";
	/** Qualifier of the <code>EasyRest.SSL</code> attribute **/
	public static final String SSL = "SSL";
	/** Qualifier of the <code>EasyRest.Method</code> attribute **/
	public static final String METHOD = "Method";
	/** Qualifier of the <code>EasyRest.Format</code> attribute **/
	public static final String FORMAT = "Format";
	/** Qualifier of the <code>EasyRest.ContentType</code> attribute **/
	public static final String CONTENTTYPE = "ContentType";
	/** Qualifier of the <code>EasyRest.AuthenticationMethod</code> attribute **/
	public static final String AUTHENTICATIONMETHOD = "AuthenticationMethod";
	/** Qualifier of the <code>EasyRest.Secret</code> attribute **/
	public static final String SECRET = "Secret";
	/** Qualifier of the <code>EasyRest.Script</code> attribute **/
	public static final String SCRIPT = "Script";
	/** Qualifier of the <code>EasyRest.SwaggerSummary</code> attribute **/
	public static final String SWAGGERSUMMARY = "SwaggerSummary";
	/** Qualifier of the <code>EasyRest.SwaggerDescription</code> attribute **/
	public static final String SWAGGERDESCRIPTION = "SwaggerDescription";
	/** Qualifier of the <code>EasyRest.SwaggerParameters</code> attribute **/
	public static final String SWAGGERPARAMETERS = "SwaggerParameters";
	/** Qualifier of the <code>EasyRest.SwaggerRequestSchema</code> attribute **/
	public static final String SWAGGERREQUESTSCHEMA = "SwaggerRequestSchema";
	/** Qualifier of the <code>EasyRest.SwaggerResponses</code> attribute **/
	public static final String SWAGGERRESPONSES = "SwaggerResponses";
	protected static final Map<String, AttributeMode> DEFAULT_INITIAL_ATTRIBUTES;
	static
	{
		final Map<String, AttributeMode> tmp = new HashMap<String, AttributeMode>();
		tmp.put(NAME, AttributeMode.INITIAL);
		tmp.put(PATH, AttributeMode.INITIAL);
		tmp.put(SSL, AttributeMode.INITIAL);
		tmp.put(METHOD, AttributeMode.INITIAL);
		tmp.put(FORMAT, AttributeMode.INITIAL);
		tmp.put(CONTENTTYPE, AttributeMode.INITIAL);
		tmp.put(AUTHENTICATIONMETHOD, AttributeMode.INITIAL);
		tmp.put(SECRET, AttributeMode.INITIAL);
		tmp.put(SCRIPT, AttributeMode.INITIAL);
		tmp.put(SWAGGERSUMMARY, AttributeMode.INITIAL);
		tmp.put(SWAGGERDESCRIPTION, AttributeMode.INITIAL);
		tmp.put(SWAGGERPARAMETERS, AttributeMode.INITIAL);
		tmp.put(SWAGGERREQUESTSCHEMA, AttributeMode.INITIAL);
		tmp.put(SWAGGERRESPONSES, AttributeMode.INITIAL);
		DEFAULT_INITIAL_ATTRIBUTES = Collections.unmodifiableMap(tmp);
	}
	@Override
	protected Map<String, AttributeMode> getDefaultAttributeModes()
	{
		return DEFAULT_INITIAL_ATTRIBUTES;
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.AuthenticationMethod</code> attribute.
	 * @return the AuthenticationMethod - Authentication Method. None, OAuth, Basic Auth, JWT
	 */
	public EnumerationValue getAuthenticationMethod(final SessionContext ctx)
	{
		return (EnumerationValue)getProperty( ctx, "AuthenticationMethod".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.AuthenticationMethod</code> attribute.
	 * @return the AuthenticationMethod - Authentication Method. None, OAuth, Basic Auth, JWT
	 */
	public EnumerationValue getAuthenticationMethod()
	{
		return getAuthenticationMethod( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.AuthenticationMethod</code> attribute. 
	 * @param value the AuthenticationMethod - Authentication Method. None, OAuth, Basic Auth, JWT
	 */
	public void setAuthenticationMethod(final SessionContext ctx, final EnumerationValue value)
	{
		setProperty(ctx, "AuthenticationMethod".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.AuthenticationMethod</code> attribute. 
	 * @param value the AuthenticationMethod - Authentication Method. None, OAuth, Basic Auth, JWT
	 */
	public void setAuthenticationMethod(final EnumerationValue value)
	{
		setAuthenticationMethod( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.ContentType</code> attribute.
	 * @return the ContentType - Content type of the response. TEXT (text/plain), JSON (application/json), XML (application/xml) or HTML (text/html)
	 */
	public EnumerationValue getContentType(final SessionContext ctx)
	{
		return (EnumerationValue)getProperty( ctx, "ContentType".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.ContentType</code> attribute.
	 * @return the ContentType - Content type of the response. TEXT (text/plain), JSON (application/json), XML (application/xml) or HTML (text/html)
	 */
	public EnumerationValue getContentType()
	{
		return getContentType( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.ContentType</code> attribute. 
	 * @param value the ContentType - Content type of the response. TEXT (text/plain), JSON (application/json), XML (application/xml) or HTML (text/html)
	 */
	public void setContentType(final SessionContext ctx, final EnumerationValue value)
	{
		setProperty(ctx, "ContentType".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.ContentType</code> attribute. 
	 * @param value the ContentType - Content type of the response. TEXT (text/plain), JSON (application/json), XML (application/xml) or HTML (text/html)
	 */
	public void setContentType(final EnumerationValue value)
	{
		setContentType( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Format</code> attribute.
	 * @return the Format - Request data format. Can be NONE, JSON for 'application/json', XML for 'application/xml', FORM for 'application/x-www-form-urlencoded'
	 */
	public EnumerationValue getFormat(final SessionContext ctx)
	{
		return (EnumerationValue)getProperty( ctx, "Format".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Format</code> attribute.
	 * @return the Format - Request data format. Can be NONE, JSON for 'application/json', XML for 'application/xml', FORM for 'application/x-www-form-urlencoded'
	 */
	public EnumerationValue getFormat()
	{
		return getFormat( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Format</code> attribute. 
	 * @param value the Format - Request data format. Can be NONE, JSON for 'application/json', XML for 'application/xml', FORM for 'application/x-www-form-urlencoded'
	 */
	public void setFormat(final SessionContext ctx, final EnumerationValue value)
	{
		setProperty(ctx, "Format".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Format</code> attribute. 
	 * @param value the Format - Request data format. Can be NONE, JSON for 'application/json', XML for 'application/xml', FORM for 'application/x-www-form-urlencoded'
	 */
	public void setFormat(final EnumerationValue value)
	{
		setFormat( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Method</code> attribute.
	 * @return the Method - The HTTP Method to be used for this easyrest
	 */
	public EnumerationValue getMethod(final SessionContext ctx)
	{
		return (EnumerationValue)getProperty( ctx, "Method".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Method</code> attribute.
	 * @return the Method - The HTTP Method to be used for this easyrest
	 */
	public EnumerationValue getMethod()
	{
		return getMethod( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Method</code> attribute. 
	 * @param value the Method - The HTTP Method to be used for this easyrest
	 */
	public void setMethod(final SessionContext ctx, final EnumerationValue value)
	{
		setProperty(ctx, "Method".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Method</code> attribute. 
	 * @param value the Method - The HTTP Method to be used for this easyrest
	 */
	public void setMethod(final EnumerationValue value)
	{
		setMethod( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Name</code> attribute.
	 * @return the Name - Name of the Easy Rest service. Should be unique.
	 */
	public String getName(final SessionContext ctx)
	{
		return (String)getProperty( ctx, "Name".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Name</code> attribute.
	 * @return the Name - Name of the Easy Rest service. Should be unique.
	 */
	public String getName()
	{
		return getName( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Name</code> attribute. 
	 * @param value the Name - Name of the Easy Rest service. Should be unique.
	 */
	public void setName(final SessionContext ctx, final String value)
	{
		setProperty(ctx, "Name".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Name</code> attribute. 
	 * @param value the Name - Name of the Easy Rest service. Should be unique.
	 */
	public void setName(final String value)
	{
		setName( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Path</code> attribute.
	 * @return the Path - Path to build the publicly accessible URL (endpoint) that the easyrest provider can 
	 * 							send HTTP requests to: https://xxxx/easyrest/[path] Should be unique and well-formed
	 */
	public String getPath(final SessionContext ctx)
	{
		return (String)getProperty( ctx, "Path".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Path</code> attribute.
	 * @return the Path - Path to build the publicly accessible URL (endpoint) that the easyrest provider can 
	 * 							send HTTP requests to: https://xxxx/easyrest/[path] Should be unique and well-formed
	 */
	public String getPath()
	{
		return getPath( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Path</code> attribute. 
	 * @param value the Path - Path to build the publicly accessible URL (endpoint) that the easyrest provider can 
	 * 							send HTTP requests to: https://xxxx/easyrest/[path] Should be unique and well-formed
	 */
	public void setPath(final SessionContext ctx, final String value)
	{
		setProperty(ctx, "Path".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Path</code> attribute. 
	 * @param value the Path - Path to build the publicly accessible URL (endpoint) that the easyrest provider can 
	 * 							send HTTP requests to: https://xxxx/easyrest/[path] Should be unique and well-formed
	 */
	public void setPath(final String value)
	{
		setPath( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Script</code> attribute.
	 * @return the Script - The Groovy script that processes the easyrest request
	 */
	public String getScript(final SessionContext ctx)
	{
		return (String)getProperty( ctx, "Script".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Script</code> attribute.
	 * @return the Script - The Groovy script that processes the easyrest request
	 */
	public String getScript()
	{
		return getScript( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Script</code> attribute. 
	 * @param value the Script - The Groovy script that processes the easyrest request
	 */
	public void setScript(final SessionContext ctx, final String value)
	{
		setProperty(ctx, "Script".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Script</code> attribute. 
	 * @param value the Script - The Groovy script that processes the easyrest request
	 */
	public void setScript(final String value)
	{
		setScript( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Secret</code> attribute.
	 * @return the Secret - This is an optional free text field where you can put the secret or token of the easyrest provider.
	 * 							It is recommended you store the secret here rather than directly in the Grovvy script so you do not share the
	 * 							secret in non-production environment.
	 */
	public String getSecret(final SessionContext ctx)
	{
		return (String)getProperty( ctx, "Secret".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.Secret</code> attribute.
	 * @return the Secret - This is an optional free text field where you can put the secret or token of the easyrest provider.
	 * 							It is recommended you store the secret here rather than directly in the Grovvy script so you do not share the
	 * 							secret in non-production environment.
	 */
	public String getSecret()
	{
		return getSecret( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Secret</code> attribute. 
	 * @param value the Secret - This is an optional free text field where you can put the secret or token of the easyrest provider.
	 * 							It is recommended you store the secret here rather than directly in the Grovvy script so you do not share the
	 * 							secret in non-production environment.
	 */
	public void setSecret(final SessionContext ctx, final String value)
	{
		setProperty(ctx, "Secret".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.Secret</code> attribute. 
	 * @param value the Secret - This is an optional free text field where you can put the secret or token of the easyrest provider.
	 * 							It is recommended you store the secret here rather than directly in the Grovvy script so you do not share the
	 * 							secret in non-production environment.
	 */
	public void setSecret(final String value)
	{
		setSecret( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SSL</code> attribute.
	 * @return the SSL - Whether this entry requires SSL
	 */
	public Boolean isSSL(final SessionContext ctx)
	{
		return (Boolean)getProperty( ctx, "SSL".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SSL</code> attribute.
	 * @return the SSL - Whether this entry requires SSL
	 */
	public Boolean isSSL()
	{
		return isSSL( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SSL</code> attribute. 
	 * @return the SSL - Whether this entry requires SSL
	 */
	public boolean isSSLAsPrimitive(final SessionContext ctx)
	{
		Boolean value = isSSL( ctx );
		return value != null ? value.booleanValue() : false;
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SSL</code> attribute. 
	 * @return the SSL - Whether this entry requires SSL
	 */
	public boolean isSSLAsPrimitive()
	{
		return isSSLAsPrimitive( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SSL</code> attribute. 
	 * @param value the SSL - Whether this entry requires SSL
	 */
	public void setSSL(final SessionContext ctx, final Boolean value)
	{
		setProperty(ctx, "SSL".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SSL</code> attribute. 
	 * @param value the SSL - Whether this entry requires SSL
	 */
	public void setSSL(final Boolean value)
	{
		setSSL( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SSL</code> attribute. 
	 * @param value the SSL - Whether this entry requires SSL
	 */
	public void setSSL(final SessionContext ctx, final boolean value)
	{
		setSSL( ctx,Boolean.valueOf( value ) );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SSL</code> attribute. 
	 * @param value the SSL - Whether this entry requires SSL
	 */
	public void setSSL(final boolean value)
	{
		setSSL( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SwaggerDescription</code> attribute.
	 * @return the SwaggerDescription
	 */
	public String getSwaggerDescription(final SessionContext ctx)
	{
		return (String)getProperty( ctx, "SwaggerDescription".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SwaggerDescription</code> attribute.
	 * @return the SwaggerDescription
	 */
	public String getSwaggerDescription()
	{
		return getSwaggerDescription( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SwaggerDescription</code> attribute. 
	 * @param value the SwaggerDescription
	 */
	public void setSwaggerDescription(final SessionContext ctx, final String value)
	{
		setProperty(ctx, "SwaggerDescription".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SwaggerDescription</code> attribute. 
	 * @param value the SwaggerDescription
	 */
	public void setSwaggerDescription(final String value)
	{
		setSwaggerDescription( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SwaggerParameters</code> attribute.
	 * @return the SwaggerParameters - JSON representing Swagger Parameters
	 */
	public String getSwaggerParameters(final SessionContext ctx)
	{
		return (String)getProperty( ctx, "SwaggerParameters".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SwaggerParameters</code> attribute.
	 * @return the SwaggerParameters - JSON representing Swagger Parameters
	 */
	public String getSwaggerParameters()
	{
		return getSwaggerParameters( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SwaggerParameters</code> attribute. 
	 * @param value the SwaggerParameters - JSON representing Swagger Parameters
	 */
	public void setSwaggerParameters(final SessionContext ctx, final String value)
	{
		setProperty(ctx, "SwaggerParameters".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SwaggerParameters</code> attribute. 
	 * @param value the SwaggerParameters - JSON representing Swagger Parameters
	 */
	public void setSwaggerParameters(final String value)
	{
		setSwaggerParameters( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SwaggerRequestSchema</code> attribute.
	 * @return the SwaggerRequestSchema - JSON representing Swagger Request Schema
	 */
	public String getSwaggerRequestSchema(final SessionContext ctx)
	{
		return (String)getProperty( ctx, "SwaggerRequestSchema".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SwaggerRequestSchema</code> attribute.
	 * @return the SwaggerRequestSchema - JSON representing Swagger Request Schema
	 */
	public String getSwaggerRequestSchema()
	{
		return getSwaggerRequestSchema( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SwaggerRequestSchema</code> attribute. 
	 * @param value the SwaggerRequestSchema - JSON representing Swagger Request Schema
	 */
	public void setSwaggerRequestSchema(final SessionContext ctx, final String value)
	{
		setProperty(ctx, "SwaggerRequestSchema".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SwaggerRequestSchema</code> attribute. 
	 * @param value the SwaggerRequestSchema - JSON representing Swagger Request Schema
	 */
	public void setSwaggerRequestSchema(final String value)
	{
		setSwaggerRequestSchema( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SwaggerResponses</code> attribute.
	 * @return the SwaggerResponses - JSON representing Swagger Response
	 */
	public String getSwaggerResponses(final SessionContext ctx)
	{
		return (String)getProperty( ctx, "SwaggerResponses".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SwaggerResponses</code> attribute.
	 * @return the SwaggerResponses - JSON representing Swagger Response
	 */
	public String getSwaggerResponses()
	{
		return getSwaggerResponses( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SwaggerResponses</code> attribute. 
	 * @param value the SwaggerResponses - JSON representing Swagger Response
	 */
	public void setSwaggerResponses(final SessionContext ctx, final String value)
	{
		setProperty(ctx, "SwaggerResponses".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SwaggerResponses</code> attribute. 
	 * @param value the SwaggerResponses - JSON representing Swagger Response
	 */
	public void setSwaggerResponses(final String value)
	{
		setSwaggerResponses( getSession().getSessionContext(), value );
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SwaggerSummary</code> attribute.
	 * @return the SwaggerSummary
	 */
	public String getSwaggerSummary(final SessionContext ctx)
	{
		return (String)getProperty( ctx, "SwaggerSummary".intern());
	}
	
	/**
	 * <i>Generated method</i> - Getter of the <code>EasyRest.SwaggerSummary</code> attribute.
	 * @return the SwaggerSummary
	 */
	public String getSwaggerSummary()
	{
		return getSwaggerSummary( getSession().getSessionContext() );
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SwaggerSummary</code> attribute. 
	 * @param value the SwaggerSummary
	 */
	public void setSwaggerSummary(final SessionContext ctx, final String value)
	{
		setProperty(ctx, "SwaggerSummary".intern(),value);
	}
	
	/**
	 * <i>Generated method</i> - Setter of the <code>EasyRest.SwaggerSummary</code> attribute. 
	 * @param value the SwaggerSummary
	 */
	public void setSwaggerSummary(final String value)
	{
		setSwaggerSummary( getSession().getSessionContext(), value );
	}
	
}
