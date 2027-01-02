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

import { ComponentFixture, TestBed } from '@angular/core/testing';
import { clearMessages, notifyError, notifySuccess } from '../../utils/notification.util';
import { MessagesComponent } from './messages.component';

describe('MessagesComponent', () => {
  let page: ComponentFixture<MessagesComponent>;

  const create = async () => {
    const fixture = TestBed.createComponent(MessagesComponent);
    fixture.detectChanges();
    await vi.advanceTimersByTimeAsync(0);
    fixture.detectChanges();
    return fixture;
  };
  const text = (fixture: ComponentFixture<MessagesComponent>) => {
    fixture.detectChanges();
    return fixture.nativeElement.textContent.trim();
  };

  beforeEach(async () => {
    vi.useFakeTimers();
    vi.spyOn(console, 'error').mockImplementation(() => {});
    clearMessages();
    page = await create();
  });

  afterEach(async () => {
    TestBed.resetTestingModule();
    await vi.advanceTimersByTimeAsync(0);
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('shows an error as an alert until it is closed', async () => {
    notifyError('It failed');
    await vi.advanceTimersByTimeAsync(60_000);
    expect(text(page)).toBe('It failed');
    const alert = page.nativeElement.querySelector('[role=alert]');
    alert.querySelector('ui5-button').click();
    expect(text(page)).toBe('');
  });

  it('takes a success away after ten seconds, but not while the mouse is on it', async () => {
    notifySuccess('It works');
    expect(text(page)).toBe('It works');
    const status = page.nativeElement.querySelector('[role=status]');
    status.dispatchEvent(new Event('mouseenter'));
    await vi.advanceTimersByTimeAsync(20_000);
    expect(text(page)).toBe('It works');
    status.dispatchEvent(new Event('mouseleave'));
    await vi.advanceTimersByTimeAsync(9_999);
    expect(text(page)).toBe('It works');
    await vi.advanceTimersByTimeAsync(1);
    expect(text(page)).toBe('');
  });

  it('shows a message only in the dialog in front, and on the page again after it', async () => {
    notifyError('It failed');
    const dialog = await create();
    expect(text(dialog)).toBe('It failed');
    expect(text(page)).toBe('');
    dialog.destroy();
    await vi.advanceTimersByTimeAsync(0);
    expect(text(page)).toBe('It failed');
  });
});
