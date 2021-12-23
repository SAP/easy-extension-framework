/*
 * ----------------------------------------------------------------
 * --- WARNING: THIS FILE IS GENERATED AND WILL BE OVERWRITTEN! ---
 * --- Generated at 23 Dec 2021, 10:42:40 AM                    ---
 * ----------------------------------------------------------------
 */
package com.sap.cx.boosters.easycore.jalo;

import de.hybris.platform.directpersistence.annotation.SLDSafe;
import de.hybris.platform.jalo.Item;
import de.hybris.platform.jalo.Item.AttributeMode;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.jalo.extension.Extension;
import de.hybris.platform.jalo.extension.ExtensionManager;

import java.util.HashMap;
import java.util.Map;

import com.sap.cx.boosters.easycore.constants.EasyCoreConstants;

/**
 * Generated class for type <code>EasycoreManager</code>.
 */
@SuppressWarnings({"unused","cast"})
@SLDSafe
public class EasycoreManager extends Extension
{
	protected static final Map<String, Map<String, AttributeMode>> DEFAULT_INITIAL_ATTRIBUTES;
	static
	{
		final Map<String, Map<String, AttributeMode>> ttmp = new HashMap();
		DEFAULT_INITIAL_ATTRIBUTES = ttmp;
	}
	@Override
	public Map<String, AttributeMode> getDefaultAttributeModes(final Class<? extends Item> itemClass)
	{
		final Map<String, AttributeMode> ret = new HashMap<>();
		final Map<String, AttributeMode> attr = DEFAULT_INITIAL_ATTRIBUTES.get(itemClass.getName());
		if (attr != null)
		{
			ret.putAll(attr);
		}
		return ret;
	}

	public static final EasycoreManager getInstance()
	{
		final ExtensionManager em = JaloSession.getCurrentSession().getExtensionManager();
		return (EasycoreManager) em.getExtension(EasyCoreConstants.EXTENSIONNAME);
	}

	@Override
	public String getName()
	{
		return EasyCoreConstants.EXTENSIONNAME;
	}

}
