import { Component, input } from '@angular/core';

/** Logo FoodExpress : sigle + « Food » blanc + « Express » rouge */
@Component({
  selector: 'fx-logo',
  template: `
    <span class="logo" [style.--taille.px]="taille()">
      <img src="foodexpress-logo.png" alt="" [width]="taille()" [height]="taille()" />
      <span class="logo-texte">Food<span>Express</span></span>
    </span>
  `,
  styles: `
    @media (max-width: 380px) { :host-context(fx-navbar) .logo-texte { display:none; } }
    .logo {
      display: inline-flex;
      align-items: center;
      gap: calc(var(--taille) * 0.28);
      font-size: calc(var(--taille) * 0.6);
      line-height: 1;
    }
    img {
      border-radius: 50%;
      flex-shrink: 0;
      width: var(--taille);
      height: var(--taille);
    }
  `,
})
export class Logo {
  readonly taille = input(36);
}
