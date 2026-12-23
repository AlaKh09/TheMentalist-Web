import { Injectable, effect, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { UserResponse } from '../models';
import { UserService } from '../services/user.service';
import { AuthService } from './auth/auth.service';

/** ADMIN : demandes de compte en attente, partagées par le badge du menu Gestion et la page Utilisateurs */
@Injectable({ providedIn: 'root' })
export class DemandesCompteService {
  private readonly userService = inject(UserService);
  private readonly auth = inject(AuthService);

  readonly demandes = signal<UserResponse[]>([]);
  readonly nombre = signal(0);

  constructor() {
    // Chargées à la connexion de l'admin, puis toutes les minutes (nouvelles inscriptions)
    effect((onCleanup) => {
      if (!this.auth.estAdmin()) {
        this.demandes.set([]);
        this.nombre.set(0);
        return;
      }
      void this.rafraichir();
      const minuterie = setInterval(() => void this.rafraichir(), 60_000);
      onCleanup(() => clearInterval(minuterie));
    });
  }

  async rafraichir(): Promise<UserResponse[]> {
    try {
      const liste = await firstValueFrom(this.userService.demandes());
      this.demandes.set(liste);
      this.nombre.set(liste.length);
      return liste;
    } catch {
      return this.demandes();
    }
  }
}
