import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="shell">
      <aside class="sidebar">
        <div class="brand">
          <span class="brand-mark">TCG</span>
          <div>
            <strong>Pokémon TCG</strong>
            <small>TPI MVP</small>
          </div>
        </div>
        <nav>
          <a routerLink="/cards" routerLinkActive="active">Cartas</a>
          <a routerLink="/decks" routerLinkActive="active">Mazos</a>
          <a routerLink="/lobby" routerLinkActive="active">Lobby</a>
          <a routerLink="/game" routerLinkActive="active">Partida</a>
        </nav>
        <p class="authority">Backend = fuente de verdad. Angular solo muestra estado y envía intenciones.</p>
      </aside>

      <main class="main">
        <header class="topbar">
          <div>
            <span class="eyebrow">MVP jugable</span>
            <h1>Centro de mando Pokémon TCG</h1>
          </div>
          <span class="status-pill">REST + WS preparado</span>
        </header>
        <router-outlet />
      </main>
    </div>
  `,
  styles: `
    .shell { min-height: 100vh; display: grid; grid-template-columns: 280px 1fr; background: var(--bg); color: var(--text); }
    .sidebar { padding: 1.25rem; background: linear-gradient(180deg, #111827, #172554); color: white; position: sticky; top: 0; height: 100vh; }
    .brand { display: flex; gap: .8rem; align-items: center; margin-bottom: 2rem; }
    .brand-mark { width: 48px; height: 48px; display: grid; place-items: center; border-radius: 16px; background: #facc15; color: #111827; font-weight: 900; }
    small, .eyebrow { color: #94a3b8; display: block; }
    nav { display: grid; gap: .6rem; }
    a { color: #dbeafe; text-decoration: none; padding: .85rem 1rem; border-radius: 14px; font-weight: 700; }
    a.active, a:hover { background: rgba(255,255,255,.13); color: white; }
    .authority { margin-top: 2rem; font-size: .9rem; line-height: 1.45; color: #cbd5e1; }
    .main { padding: 1.5rem; min-width: 0; }
    .topbar { display: flex; align-items: center; justify-content: space-between; gap: 1rem; margin-bottom: 1.5rem; }
    h1 { margin: .2rem 0 0; font-size: clamp(1.5rem, 4vw, 2.4rem); }
    .status-pill { background: #dcfce7; color: #166534; border: 1px solid #86efac; padding: .5rem .8rem; border-radius: 999px; font-weight: 800; white-space: nowrap; }
    @media (max-width: 800px) {
      .shell { grid-template-columns: 1fr; }
      .sidebar { position: static; height: auto; }
      nav { grid-template-columns: repeat(4, 1fr); }
      a { text-align: center; padding: .7rem .25rem; font-size: .9rem; }
      .topbar { align-items: flex-start; flex-direction: column; }
    }
  `
})
export class App {}
