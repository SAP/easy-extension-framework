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
/// <reference path="../../../types/json-editor.d.ts" />
import {
  Component,
  OnInit,
  OnDestroy,
  ChangeDetectorRef,
  ViewEncapsulation,
  CUSTOM_ELEMENTS_SCHEMA,
  inject,
} from '@angular/core';
import { JSONEditor } from '@json-editor/json-editor';
import { AppEvent } from '../../constants';
import { TranslatePipe } from '../../i18n';

/**
 * Install wizard dialog component.
 * Registered as the <easy-installwizard> custom element.
 * Equivalent of EasyInstallWizard.svelte.
 *
 * Listens for the `easy-installwizard-open` document event to open the dialog.
 */
@Component({
  selector: 'app-easy-install-wizard',
  standalone: true,
  imports: [TranslatePipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  encapsulation: ViewEncapsulation.None,
  templateUrl: './easy-install-wizard.component.html',
})
export class EasyInstallWizardComponent implements OnInit, OnDestroy {
  extension: any = null;
  eventType: string | undefined;
  currentStep = 0;
  readonly totalSteps = 2;
  isOpen = false;

  private editor: any = null;
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly openHandler = this.handleOpen.bind(this);

  ngOnInit(): void {
    document.addEventListener(AppEvent.INSTALL_WIZARD_OPEN, this.openHandler);
  }

  ngOnDestroy(): void {
    document.removeEventListener(AppEvent.INSTALL_WIZARD_OPEN, this.openHandler);
    this.editor?.destroy();
  }

  handleOpen(event: Event): void {
    const detail = (event as CustomEvent).detail;

    this.extension = this.fetchExtension(detail);
    this.eventType = detail.eventType;

    this.editor?.destroy();
    this.editor = null;

    if (!this.extension) {
      console.error('Easy Install Wizard: Extension details not found!');
      return;
    }

    this.currentStep = 0;
    this.isOpen = true;
    this.cdr.detectChanges();

    // Initialise JSON editor after the dialog renders
    setTimeout(() => {
      const editorHolder = document.getElementById('editor_holder');
      if (!editorHolder) return;

      const configurationSchema = { schema: this.extension.configurationSchema };
      Object.assign(JSONEditor.defaults.options, {
        disable_edit_json: true,
        disable_collapse: true,
        disable_title: true,
        disable_properties: true,
        theme: 'bootstrap5',
        table_border: true,
      });

      this.editor = new JSONEditor(editorHolder, configurationSchema);

      const currentValue = this.extension.configuration;
      this.editor.on('ready', () => {
        const merged = { ...this.editor.getValue(), ...currentValue };
        this.editor.setValue(merged);
      });
    }, 100);
  }

  close(): void {
    this.isOpen = false;
    this.cdr.detectChanges();
  }

  next(): void {
    if (this.currentStep < this.totalSteps - 1) {
      this.currentStep++;
      this.cdr.detectChanges();
    }
  }

  back(): void {
    if (this.currentStep > 0) {
      this.currentStep--;
      this.cdr.detectChanges();
    }
  }

  install(): void {
    const configuration = this.editor?.getValue();

    document.dispatchEvent(
      new CustomEvent(AppEvent.EXTENSION_REFRESH, {
        detail: {
          config: false,
          configuration: JSON.stringify(configuration, null, '\t'),
        },
        bubbles: true,
        composed: true,
      })
    );

    this.close();
  }

  private fetchExtension(eventDetail: any): any | null {
    const extensionId = eventDetail.extensionId;
    for (const ext of eventDetail.extensions ?? []) {
      if (ext.id === extensionId) return ext;
    }
    return null;
  }
}
