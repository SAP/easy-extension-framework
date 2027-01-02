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

import { BehaviorSubject } from 'rxjs';

/** How long a success is shown. An error stays until the user closes it or until the action works */
export const SUCCESS_DURATION_MS = 10_000;

/** A message about an action, shown by MessagesComponent */
export interface Message {
  id: number;
  kind: 'success' | 'error';
  /** One sentence, or the reasons of an error */
  lines: string[];
  /** What the message is about. A new message takes the place of the last one about the same */
  key?: string;
  expiresAt?: number;
}

const messages = new BehaviorSubject<Message[]>([]);
let lastId = 0;

export const messages$ = messages.asObservable();

function add(message: Omit<Message, 'id'>): void {
  const others = messages.value.filter((other) => !message.key || other.key !== message.key);
  messages.next([...others, { ...message, id: ++lastId }]);
}

/** Closes one message */
export function closeMessage(id: number): void {
  messages.next(messages.value.filter((message) => message.id !== id));
}

/** Closes the messages about something, for example because it works now */
export function clearMessages(key?: string): void {
  const rest = key ? messages.value.filter((message) => message.key !== key) : [];
  if (rest.length !== messages.value.length) messages.next(rest);
}

/** Shows successes for the full time again, for example after the user has read them with the mouse on them */
export function restartSuccesses(): void {
  const expiresAt = Date.now() + SUCCESS_DURATION_MS;
  messages.next(messages.value.map((message) => (message.kind === 'success' ? { ...message, expiresAt } : message)));
}

/** Closes the successes whose time is over */
export function closeExpired(): void {
  messages.next(messages.value.filter((message) => !message.expiresAt || message.expiresAt > Date.now()));
}

/**
 * Shows a success to the user
 */
export function notifySuccess(message: string, key?: string): void {
  console.debug('[Notification]', message);
  add({ kind: 'success', lines: [message], key, expiresAt: Date.now() + SUCCESS_DURATION_MS });
}

/**
 * Shows the answer of the API, with the event ID if there is one
 */
export function notifyResponse(response: any, key?: string): void {
  if (!response?.message) {
    if (key) clearMessages(key);
    return;
  }
  notifySuccess(response.eventId ? `${response.message.replace(/\.$/, '')}. EventId: ${response.eventId}` : response.message, key);
}

/**
 * Shows an error to the user
 */
export function notifyError(message: string | string[], key?: string): void {
  console.error('[Notification Error]', message);
  add({ kind: 'error', lines: Array.isArray(message) ? message : [message], key });
}

/** The key of the message about a lost connection */
export const CONNECTION_MESSAGE = 'connection';

/** An event goes on without the page */
export function notifyConnectionLost(): void {
  if (!messages.value.some((message) => message.key === CONNECTION_MESSAGE)) {
    notifyError('The connection was lost. The work goes on in the shop.', CONNECTION_MESSAGE);
  }
}
