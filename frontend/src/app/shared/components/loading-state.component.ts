import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-loading-state',
  template: `<div class="panel state"><span class="spinner"></span>{{ label }}</div>`,
  styles: `.state{display:flex;align-items:center;gap:.7rem;color:var(--muted);font-weight:800}.spinner{width:18px;height:18px;border:3px solid #bfdbfe;border-top-color:#2563eb;border-radius:50%;animation:spin 1s linear infinite}@keyframes spin{to{transform:rotate(360deg)}}`
})
export class LoadingStateComponent { @Input() label = 'Cargando...'; }
