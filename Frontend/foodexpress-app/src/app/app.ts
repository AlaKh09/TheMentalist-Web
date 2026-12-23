import { Component, inject, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { MatSidenavContent, MatSidenavModule } from '@angular/material/sidenav';
import { filter } from 'rxjs';
import { MenuMobile } from './core/navigation';
import { Footer } from './shared/components/footer';
import { Navbar } from './shared/components/navbar';
import { PendingBanner } from './shared/components/pending-banner';
import { SidenavMenu } from './shared/components/sidenav-menu';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, MatSidenavModule, Navbar, PendingBanner, Footer, SidenavMenu],
  template: `
    <mat-sidenav-container class="conteneur">
      <mat-sidenav mode="over" [opened]="menuMobile.ouvert()" (closedStart)="menuMobile.fermer()" class="sidenav">
        <fx-sidenav-menu />
      </mat-sidenav>
      <mat-sidenav-content class="contenu">
        <fx-navbar />
        <fx-bandeau-compte />
        <main>
          <router-outlet />
        </main>
        <fx-footer />
      </mat-sidenav-content>
    </mat-sidenav-container>
  `,
  styles: `
    .conteneur { min-height: 100vh; background: var(--fx-fond); }
    .contenu { display: flex; flex-direction: column; min-height: 100vh; }
    main { flex: 1; }
    .sidenav { background: var(--fx-carte); border-right: 1px solid var(--fx-bordure); }
  `,
})
export class App {
  protected readonly menuMobile = inject(MenuMobile);
  private readonly contenu = viewChild(MatSidenavContent);

  constructor() {
    // Le défilement se fait dans mat-sidenav-content : retour en haut à chaque page
    inject(Router)
      .events.pipe(
        filter((e) => e instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.contenu()?.scrollTo({ top: 0 }));
  }
}
