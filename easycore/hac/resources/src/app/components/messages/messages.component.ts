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

import {
  Component,
  OnInit,
  OnDestroy,
  ChangeDetectorRef,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  inject,
} from '@angular/core';
import { BehaviorSubject, Subscription, combineLatest } from 'rxjs';
import { TranslatePipe } from '../../i18n';
import { Message, closeExpired, closeMessage, messages$, restartSuccesses } from '../../utils/notification.util';

/** The places that can show messages, the last one is in front */
const places = new BehaviorSubject<MessagesComponent[]>([]);

/**
 * Shows the messages about the actions of the user. The page has one of it, and each dialog while it is open. Only the one in front
 * shows the messages, so they are where the user looks, and are read out once.
 */
@Component({
  selector: 'app-messages',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './messages.component.html',
  styleUrl: './messages.component.scss',
})
export class MessagesComponent implements OnInit, OnDestroy {
  errors: Message[] = [];
  successes: Message[] = [];

  private paused = false;
  private timer: ReturnType<typeof setTimeout> | undefined;
  private subscription: Subscription | undefined;
  private readonly cdr = inject(ChangeDetectorRef);

  ngOnInit(): void {
    // Not while the page is being checked, because another place changes too
    queueMicrotask(() => {
      if (this.subscription?.closed) return;
      places.next([...places.value, this]);
    });
    this.subscription = combineLatest([messages$, places]).subscribe(([messages, all]) => {
      const shown = all.at(-1) === this ? messages : [];
      this.errors = shown.filter((message) => message.kind === 'error');
      this.successes = shown.filter((message) => message.kind === 'success');
      this.schedule();
      this.cdr.markForCheck();
    });
  }

  ngOnDestroy(): void {
    clearTimeout(this.timer);
    this.subscription?.unsubscribe();
    queueMicrotask(() => places.next(places.value.filter((place) => place !== this)));
  }

  close(message: Message): void {
    closeMessage(message.id);
  }

  /** A message does not go away while the mouse or the focus is on it */
  pause(): void {
    this.paused = true;
    clearTimeout(this.timer);
  }

  resume(): void {
    this.paused = false;
    restartSuccesses();
  }

  private schedule(): void {
    clearTimeout(this.timer);
    if (this.paused || !this.successes.length) return;
    const next = Math.min(...this.successes.map((message) => message.expiresAt ?? Infinity));
    this.timer = setTimeout(() => closeExpired(), Math.max(0, next - Date.now()));
  }
}
