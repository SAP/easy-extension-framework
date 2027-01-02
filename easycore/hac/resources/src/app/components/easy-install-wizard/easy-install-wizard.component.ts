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
import { TranslationService } from '../../i18n/translation.service';
import { Extension } from '../../models';
import { EasyInstallerService, ExtensionActionService, ScreenService } from '../../services';
import { getContextPath, getCSRFHeaders } from '../../utils';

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
  extension: Extension | null = null;
  repoCode = '';
  eventType: string | undefined;
  currentStep = 0;
  readonly totalSteps = 2;
  isOpen = false;
  isSending = false;

  /** The fields that the user has to correct */
  problems: SettingProblem[] = [];
  /** The secret settings in the rows of a list. Nobody knows which row they belong to, so they can't keep their value */
  lostSecrets = '';
  /** Why the server has refused the installation */
  reasons: string[] = [];

  private editor: JSONEditor | null = null;
  protected readonly screen = inject(ScreenService);
  private readonly actions = inject(ExtensionActionService);
  private readonly easyInstallerService = inject(EasyInstallerService);
  private readonly translation = inject(TranslationService);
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
    this.repoCode = detail.repoCode;
    this.problems = [];
    this.reasons = [];
    this.lostSecrets = '';
    this.isSending = false;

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

      Object.assign(JSONEditor.defaults.options, {
        disable_edit_json: true,
        disable_collapse: true,
        disable_title: true,
        disable_properties: true,
        theme: 'bootstrap5',
        table_border: true,
      });

      const editor = new JSONEditor(editorHolder, { schema: this.extension!.configurationSchema });
      this.editor = editor;
      editor.on('ready', () => {
        editor.setValue({ ...editor.getValue(), ...this.storedSettings() });
        for (const name of this.extension?.hiddenSettings ?? []) {
          const input = this.inputOf(name);
          if (input) {
            input.value = '';
            input.placeholder = this.translation.translate('wizard.storedSecret');
          }
        }
        this.lostSecrets = (this.extension?.hiddenSettings ?? []).filter((name) => isInList(this.storedSettings(), name)).join(', ');
        this.cdr.detectChanges();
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

  async install(): Promise<void> {
    // Two clicks send one request
    if (this.isSending || !this.extension || !this.editor) return;

    const configuration = this.editor.getValue() ?? {};
    const keptSettings = (this.extension.hiddenSettings ?? []).filter((name) => this.isKept(name, configuration));
    keptSettings.forEach((name) => removeSetting(configuration, name));

    this.reasons = [];
    this.problems = this.findProblems(configuration, keptSettings);
    this.markProblems();
    if (this.problems.length) {
      this.cdr.detectChanges();
      this.inputOf(this.problems[0].name)?.focus();
      return;
    }

    const { id } = this.extension;
    const repoCode = this.repoCode;
    this.isSending = true;
    this.cdr.detectChanges();
    this.reasons = await this.actions.start(id, repoCode, () =>
      this.easyInstallerService.installExtension(repoCode, id, JSON.stringify(configuration), getContextPath(), getCSRFHeaders(), keptSettings)
    );
    this.isSending = false;
    if (this.reasons.length) {
      this.cdr.detectChanges();
    } else {
      this.close();
    }
  }

  /** The values of the last installation that the schema still has */
  private storedSettings(): Record<string, unknown> {
    const stored = this.extension?.installConfiguration ?? {};
    const properties = this.extension?.configurationSchema?.['properties'] as Record<string, unknown> | undefined;
    return properties ? Object.fromEntries(Object.entries(stored).filter(([name]) => name in properties)) : stored;
  }

  /** A secret setting keeps its value if the user has entered no other one */
  private isKept(name: string, configuration: Record<string, unknown>): boolean {
    const input = this.inputOf(name);
    return input ? input.value === '' : !isInList(configuration, name) && isEmpty(valueOf(configuration, name));
  }

  private findProblems(configuration: Record<string, unknown>, keptSettings: string[]): SettingProblem[] {
    const problems = new Map<string, SettingProblem>();
    const add = (name: string, text: string) => {
      if (!problems.has(name) && !keptSettings.includes(name)) problems.set(name, { name, text });
    };
    const schema = this.extension?.configurationSchema as Schema | undefined;
    for (const name of findMissing(schema, configuration)) {
      add(name, this.translation.translate('wizard.valueMissing', { field: labelOf(schema, name) }));
    }
    for (const { path, message } of this.editor!.validate()) {
      const name = path.replace(/^root\.?/, '');
      add(name, this.translation.translate('wizard.valueWrong', { field: labelOf(schema, name), reason: message }));
    }
    return [...problems.values()];
  }

  /** So that a screen reader says what is wrong in a field */
  private markProblems(): void {
    document.querySelectorAll('#editor_holder [aria-invalid]').forEach((input) => {
      input.removeAttribute('aria-invalid');
      input.removeAttribute('aria-describedby');
    });
    this.problems.forEach(({ name }, index) => {
      const input = this.inputOf(name);
      input?.setAttribute('aria-invalid', 'true');
      input?.setAttribute('aria-describedby', `easy-wizard-problem-${index}`);
    });
  }

  private inputOf(name: string): HTMLInputElement | undefined {
    return this.editor?.getEditor(name ? `root.${name}` : 'root')?.input;
  }

  private fetchExtension(eventDetail: any): Extension | null {
    const extensionId = eventDetail.extensionId;
    for (const ext of eventDetail.extensions ?? []) {
      if (ext.id === extensionId) return ext;
    }
    return null;
  }
}

interface SettingProblem {
  name: string;
  text: string;
}

interface Schema {
  title?: string;
  required?: string[] | boolean;
  properties?: Record<string, Schema>;
}

/** The required settings without a value. The editor accepts an empty text for them. */
function findMissing(schema: Schema | undefined, values: any, path = ''): string[] {
  return Object.entries(schema?.properties ?? {}).flatMap(([name, property]) => {
    const value = values?.[name];
    const isRequired = property.required === true || (Array.isArray(schema?.required) && schema.required.includes(name));
    if (value === undefined || value === null || value === '') {
      return isRequired ? [path + name] : [];
    }
    return findMissing(property, value, `${path}${name}.`);
  });
}

function labelOf(schema: Schema | undefined, name: string): string {
  const property = name.split('.').reduce<Schema | undefined>((parent, part) => parent?.properties?.[part], schema);
  return property?.title ?? name;
}

function valueOf(values: any, name: string): unknown {
  return name.split('.').reduce((value, part) => value?.[part], values);
}

/** If the setting is in the rows of a list */
function isInList(values: any, name: string): boolean {
  const outer = name.split('.').slice(0, -1);
  return outer.some((_, index) => Array.isArray(valueOf(values, outer.slice(0, index + 1).join('.'))));
}

function isEmpty(value: unknown): boolean {
  if (value && typeof value === 'object') return Object.values(value).every(isEmpty);
  return value === undefined || value === null || value === '';
}

function removeSetting(values: any, name: string): void {
  const parts = name.split('.');
  const last = parts.pop()!;
  const parent = parts.reduce((value, part) => value?.[part], values);
  if (parent) delete parent[last];
}
