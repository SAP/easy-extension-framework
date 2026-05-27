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
import { EasyEventService } from '../../services';
import { getCSRFHeaders, getContextPath, handleApiError, createLogger } from '../../utils';
import { AppEvent } from '../../constants';
import { EventSummaryPanelComponent } from './event-summary-panel/event-summary-panel.component';
import { ClusterLogPanelComponent } from './cluster-log-panel/cluster-log-panel.component';
import { TranslatePipe } from '../../i18n';

/**
 * Event details dialog component.
 * Registered as the <easy-event-details> custom element.
 *
 * Listens for the `open-easy-event-details` document event to open the dialog.
 */
@Component({
  selector: 'app-easy-event-details',
  standalone: true,
  imports: [EventSummaryPanelComponent, ClusterLogPanelComponent, TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './easy-event-details.component.html',
})
export class EasyEventDetailsComponent implements OnInit, OnDestroy {
  isOpen = false;
  isLoading = false;
  headerText = '';
  eventState = 'Information';
  eventData: any = null;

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
      const data = await this.easyEventService.getEventDetails(
        detail.repoCode,
        detail.extensionId,
        getContextPath(),
        getCSRFHeaders()
      );
      this.logger.debug('Event data received:', data);
      this.eventData = data;
      this.headerText = `Logs for latest event ('${data.eventId}') on Easy extension '${data.extensionId}'`;
      this.eventState = 'Information';
    } catch (error: any) {
      this.eventData = null;
      this.headerText = 'Error';
      this.eventState = 'Error';
      handleApiError(error, 'EasyEventDetails', 'Failed to load event details');
    } finally {
      this.isLoading = false;
      this.cdr.detectChanges();
    }
  }

  close(): void {
    this.isOpen = false;
    this.cdr.detectChanges();
  }

  onKeydown(e: KeyboardEvent): void {
    if (e.key === 'Enter') this.close();
  }
}
