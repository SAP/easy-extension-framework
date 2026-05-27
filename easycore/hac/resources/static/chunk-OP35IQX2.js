/*
 * [y] hybris Platform
 *
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 *
 * This software is the confidential and proprietary information of SAP
 * ("Confidential Information"). You shall not disclose such Confidential
 * Information and shall use it only in accordance with the terms of the
 * license agreement you entered into with SAP.
 */

import"./chunk-I4MTPUBM.js";var o=class{constructor(t){this._onComposition=()=>{this._component.updateCompositionState(!0)},this._onCompositionEnd=()=>{this._component.updateCompositionState(!1)},this._component=t}addEventListeners(){let t=this._component.getInputEl();t&&(t.addEventListener("compositionstart",this._onComposition),t.addEventListener("compositionupdate",this._onComposition),t.addEventListener("compositionend",this._onCompositionEnd))}removeEventListeners(){let t=this._component.getInputEl();t&&(t.removeEventListener("compositionstart",this._onComposition),t.removeEventListener("compositionupdate",this._onComposition),t.removeEventListener("compositionend",this._onCompositionEnd))}};export{o as default};
