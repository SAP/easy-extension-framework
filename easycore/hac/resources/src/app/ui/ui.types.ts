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

export type EventStatus = 'CREATED' | 'SUCCESS' | 'RUNNING' | 'WARNING' | 'FAILED';

export type DesignType = 'Default' | 'Positive' | 'Information' | 'Attention' | 'Negative';

export type ProgressValueState = 'Success' | 'Warning' | 'Information' | 'Error';

export type TaskName =
  | 'GENERIC'
  | 'UPDATEREPOSITORY'
  | 'SYNCHRONIZEWITHBLOBSTORAGE'
  | 'VALIDATION'
  | 'EXTENSIONCOPY'
  | 'LOADPROPERTIES'
  | 'LOADBEANS'
  | 'IMPEXIMPORT'
  | 'INITSCRIPT'
  | 'VERSIONUPDATE'
  | 'UNLOADPROPERTIES'
  | 'RELOADDEPENDENTS'
  | 'PROCESSEXTENSIONS'
  | 'LOADMODELCLASSES'
  | 'EASYTYPE'
  | 'BACKOFFICECONFIGUPDATE'
  | 'BACKOFFICECONFIGUNINSTALL';
