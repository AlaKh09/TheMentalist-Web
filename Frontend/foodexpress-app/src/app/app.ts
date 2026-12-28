import { AuthService } from './core/auth/auth.service';
import { Component, effect, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { MatSidenavContent, MatSidenavModule } from '@angular/material/sidenav';
import { filter } from 'rxjs';
import { MenuMobile } from './core/navigation';
import { Footer } from './shared/components/footer';
import { Navbar } from './shared/components/navbar';
import { PendingBanner } from './shared/components/pending-banner';
import { SidenavMenu } from './shared/components/sidenav-menu';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterOutlet, MatSidenavModule, Navbar, PendingBanner, Footer, SidenavMenu],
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
        @if (auth.peutAcheter()) {
          <a class="aide" routerLink="/client/aide" aria-label="Aide">💬 Aide</a>
        }
      </mat-sidenav-content>
    </mat-sidenav-container>
  `,
  styles: `
    .aide { position: fixed; right: 1rem; bottom: 1rem; z-index: 20; padding: 0.8rem 1.2rem; border-radius: 2rem; background: var(--fx-rouge); color: #fff; text-decoration: none; }
    .conteneur { min-height: 100vh; background: var(--fx-fond); }
    .contenu { display: flex; flex-direction: column; min-height: 100vh; }
    main { flex: 1; }
    .sidenav { background: var(--fx-carte); border-right: 1px solid var(--fx-bordure); }
  `,
})
export class App {
  protected readonly menuMobile = inject(MenuMobile);
  private readonly contenu = viewChild(MatSidenavContent);

  protected readonly auth = inject(AuthService);
  private readonly url = signal('');

  constructor() {
    const router = inject(Router);
    router.events
      .pipe(filter((e) => e instanceof NavigationEnd), takeUntilDestroyed())
      .subscribe((e) => this.url.set((e as NavigationEnd).urlAfterRedirects));
    // téléphone obligatoire : tout compte sans numéro est renvoyé vers son profil
    effect(() => {
      const p = this.auth.profil();
      const url = this.url();
      if (p && !p.telephone && !this.auth.estAdmin() && this.auth.aUnRole('CLIENT', 'RESTAURATEUR', 'LIVREUR')
          && url && !url.startsWith('/client/profil')) {
        void router.navigateByUrl('/client/profil');
      }
    });
    // Le défilement se fait dans mat-sidenav-content : retour en haut à chaque page
    inject(Router)
      .events.pipe(
        filter((e) => e instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.contenu()?.scrollTo({ top: 0 }));
  }
}
