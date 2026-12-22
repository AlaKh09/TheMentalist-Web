import { Component } from '@angular/core';
import { Logo } from './logo';

@Component({
  selector: 'fx-footer',
  imports: [Logo],
  template: `
    <footer>
      <fx-logo [taille]="34" />
      <p>Application de livraison 100 % tunisienne</p>
      <small>© {{ annee }} FoodExpress — Projet microservices</small>
    </footer>
  `,
  styles: `
    footer {
      background: var(--fx-carte);
      border-top: 1px solid var(--fx-bordure);
      color: var(--fx-texte-3);
      text-align: center;
      padding: 2rem 1rem;
      margin-top: 3rem;
    }
    p { margin: 0.7rem 0 0.3rem; }
    small { color: var(--fx-texte-2); }
  `,
})
export class Footer {
  protected readonly annee = new Date().getFullYear();
}
