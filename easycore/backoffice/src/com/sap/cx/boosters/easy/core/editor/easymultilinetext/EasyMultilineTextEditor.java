/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.editor.easymultilinetext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.zkoss.zk.ui.WrongValueException;
import org.zkoss.zul.Textbox;

import com.hybris.cockpitng.editor.defaulttext.DefaultTextEditor;
import com.hybris.cockpitng.editors.EditorContext;
import com.hybris.cockpitng.util.UITools;


public class EasyMultilineTextEditor extends DefaultTextEditor
{

	private static final String ROWS_PARAM = "rows";

	private static final Logger LOG = LoggerFactory.getLogger(EasyMultilineTextEditor.class);

	@Override
	protected void initAdditionalParameters(final Textbox editorView, final EditorContext<String> context)
	{
		super.initAdditionalParameters(editorView, context);

		final Object rows = context.getParameter(ROWS_PARAM);
		if (rows instanceof String)
		{
			try
			{
				editorView.setRows(Integer.parseInt((String) rows));
				UITools.removeSClass(editorView, "ye-rows-height");
				UITools.addStyle(editorView, "height", "auto");
				UITools.addStyle(editorView, "overflow-y", "scroll");
			}
			catch (final WrongValueException e)
			{
				LOG.error(e.getMessage(), e);
			}
		}
	}

}
