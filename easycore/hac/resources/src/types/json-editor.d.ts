declare module '@json-editor/json-editor' {
  export class JSONEditor {
    constructor(element: HTMLElement, options: any);
    static defaults: {
      options: {
        disable_edit_json?: boolean;
        disable_collapse?: boolean;
        disable_title?: boolean;
        disable_properties?: boolean;
        theme?: string;
        table_border?: boolean;
      };
    };
    on(event: string, callback: () => void): void;
    getValue(): any;
    setValue(value: any): void;
    /** The problems of the current values */
    validate(): { path: string; property: string; message: string }[];
    getEditor(path: string): { input?: HTMLInputElement } | undefined;
    destroy(): void;
  }
}
