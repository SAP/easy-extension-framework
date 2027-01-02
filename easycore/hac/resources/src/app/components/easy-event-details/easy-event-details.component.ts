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
import { EasyEventService, ScreenService } from '../../services';
import { getCSRFHeaders, getContextPath, handleApiError, createLogger } from '../../utils';
import { AppEvent } from '../../constants';
import { MessagesComponent } from '../messages/messages.component';
import { TranslatePipe } from '../../i18n';
import { COLOR_SCHEME_BY_STATUS, BADGE_ICON_BY_STATUS, VALUE_STATE_BY_STATUS } from '../../ui';
import { EventSummaryPanelComponent } from './event-summary-panel/event-summary-panel.component';
import { ClusterLogPanelComponent } from './cluster-log-panel/cluster-log-panel.component';

@Component({
  selector: 'app-easy-event-details',
  standalone: true,
  imports: [MessagesComponent, TranslatePipe, EventSummaryPanelComponent, ClusterLogPanelComponent],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './easy-event-details.component.html',
  styleUrl: './easy-event-details.component.scss',
})
export class EasyEventDetailsComponent implements OnInit, OnDestroy {
  isOpen = false;
  isLoading = false;
  eventData: any = null;

  readonly colorSchemeByStatus = COLOR_SCHEME_BY_STATUS;
  readonly badgeIconByStatus = BADGE_ICON_BY_STATUS;
  readonly tagDesignByStatus = VALUE_STATE_BY_STATUS;
  readonly objectKeys = Object.keys;

  protected readonly screen = inject(ScreenService);
  private readonly easyEventService = inject(EasyEventService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly logger = createLogger('EasyEventDetails');
  private readonly openHandler = this.handleOpen.bind(this);

  ngOnInit(): void {
    document.addEventListener(AppEvent.EVENT_DETAILS_OPEN, this.openHandler);
  }

  ngOnDestroy(): void {
    document.removeEventListener(AppEvent.EVENT_DETAILS_OPEN, this.openHandler);
  }

  async handleOpen(event: Event): Promise<void> {
    const detail = (event as CustomEvent).detail;
    this.logger.debug('Received open-easy-event-details event', detail);

    this.isLoading = true;
    this.isOpen = true;
    this.eventData = null;
    this.cdr.detectChanges();

    try {
      const data = detail.eventId
        ? await this.easyEventService.getEvent(detail.eventId, getContextPath(), getCSRFHeaders())
        : await this.easyEventService.getEventDetails(
          detail.repoCode,
          detail.extensionId,
          getContextPath(),
          getCSRFHeaders()
        );
      this.logger.debug('Event data received:', data);
      this.eventData = data;
    } catch (error: any) {
      this.eventData = null;
      handleApiError(error, 'EasyEventDetails', 'Failed to load event details');
    } finally {
      this.isLoading = false;
      this.cdr.detectChanges();
    }
  }

  openEvent(eventId: string): Promise<void> {
    return this.handleOpen(new CustomEvent(AppEvent.EVENT_DETAILS_OPEN, { detail: { eventId } }));
  }

  close(): void {
    this.isOpen = false;
    this.cdr.detectChanges();
  }
}
