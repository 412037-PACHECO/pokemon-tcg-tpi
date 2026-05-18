import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-error-state',
  template: `<div class="panel error"><strong>Ups.</strong> {{ message }}</div>`,
  styles: `.error{border-color:#fecaca;background:#fef2f2;color:#991b1b}`
})
export class ErrorStateComponent { @Input() message = 'No se pudo completar la operación.'; }
