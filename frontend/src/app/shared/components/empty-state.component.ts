import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-empty-state',
  template: `<div class="panel empty"><strong>{{ title }}</strong><p>{{ detail }}</p></div>`,
  styles: `.empty{text-align:center;color:var(--muted)}.empty strong{color:var(--text);font-size:1.1rem}.empty p{margin:.35rem 0 0}`
})
export class EmptyStateComponent {
  @Input() title = 'Sin datos';
  @Input() detail = 'No hay contenido para mostrar todavía.';
}
