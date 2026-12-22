import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { AfterViewInit, Component, TemplateRef, computed, effect, input, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginator, MatPaginatorModule } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatSort, MatSortModule } from '@angular/material/sort';
import { MatTableDataSource, MatTableModule } from '@angular/material/table';
import { LibellePipe } from '../pipes/libelle.pipe';
import { PrixPipe } from '../pipes/prix.pipe';
import { StatusBadge } from './status-badge';

export interface Colonne {
  cle: string;
  libelle: string;
  type?: 'texte' | 'date' | 'prix' | 'statut' | 'enum';
}

type Ligne = Record<string, unknown>;

/** Tableau générique : recherche, filtre par statut, tri et pagination */
@Component({
  selector: 'fx-table',
  imports: [
    MatTableModule,
    MatSortModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatIconModule,
    FormsModule,
    DatePipe,
    NgTemplateOutlet,
    StatusBadge,
    LibellePipe,
    PrixPipe,
  ],
  template: `
    <div class="filtres">
      <mat-form-field appearance="outline" subscriptSizing="dynamic">
        <mat-label>Rechercher</mat-label>
        <mat-icon matPrefix>search</mat-icon>
        <input matInput [ngModel]="recherche()" (ngModelChange)="recherche.set($event)" />
      </mat-form-field>
      @if (statuts().length) {
        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Statut</mat-label>
          <mat-select [ngModel]="statut()" (ngModelChange)="statut.set($event)">
            <mat-option value="">Tous</mat-option>
            @for (s of statuts(); track s) {
              <mat-option [value]="s">{{ s | libelle }}</mat-option>
            }
          </mat-select>
        </mat-form-field>
      }
      <span class="compteur">{{ source.filteredData.length }} résultat(s)</span>
    </div>

    <div class="table-conteneur">
      <table mat-table [dataSource]="source" matSort>
        @for (col of colonnes(); track col.cle) {
          <ng-container [matColumnDef]="col.cle">
            <th mat-header-cell *matHeaderCellDef mat-sort-header>{{ col.libelle }}</th>
            <td mat-cell *matCellDef="let ligne">
              @switch (col.type) {
                @case ('date') { {{ $any(ligne[col.cle]) | date: 'dd/MM/yyyy HH:mm' }} }
                @case ('prix') { {{ $any(ligne[col.cle]) | prix }} }
                @case ('statut') { <fx-statut [statut]="$any(ligne[col.cle])" /> }
                @case ('enum') { {{ $any(ligne[col.cle]) | libelle }} }
                @default { {{ ligne[col.cle] ?? '—' }} }
              }
            </td>
          </ng-container>
        }
        <ng-container matColumnDef="actions" stickyEnd>
          <th mat-header-cell *matHeaderCellDef></th>
          <td mat-cell *matCellDef="let ligne" class="actions">
            @if (actions(); as tpl) {
              <ng-container *ngTemplateOutlet="tpl; context: { $implicit: ligne }" />
            }
          </td>
        </ng-container>
        <tr mat-header-row *matHeaderRowDef="colonnesAffichees()"></tr>
        <tr mat-row *matRowDef="let ligne; columns: colonnesAffichees()"></tr>
        <tr class="mat-row" *matNoDataRow>
          <td class="aucun" [attr.colspan]="colonnesAffichees().length">{{ messageVide() }}</td>
        </tr>
      </table>
    </div>
    <mat-paginator [pageSizeOptions]="[10, 25, 50]" showFirstLastButtons />
  `,
  styles: `
    .filtres {
      display: flex;
      flex-wrap: wrap;
      gap: 1rem;
      align-items: center;
      margin-bottom: 1rem;
    }
    :host { display: block; min-width: 0; max-width: 100%; }
    .filtres mat-form-field { flex: 1 1 200px; min-width: 0; max-width: 320px; }
    .compteur { color: var(--fx-texte-2); margin-left: auto; }
    /* Défilement horizontal uniquement dans le tableau (petit écran) */
    .table-conteneur { overflow-x: auto; max-width: 100%; }
    table { width: 100%; }
    td.mat-mdc-cell, th.mat-mdc-header-cell { white-space: nowrap; }
    /* Colonne d'actions toujours visible (collée à droite) */
    .actions { text-align: right; white-space: nowrap; }
    /* fond et ombre de la colonne collée : voir styles.scss (.mat-mdc-table-sticky-border-elem-right) */
    .aucun { padding: 2rem; text-align: center; color: var(--fx-texte-2); }
  `,
})
export class DataTable implements AfterViewInit {
  readonly colonnes = input.required<Colonne[]>();
  readonly donnees = input.required<object[]>();
  readonly statuts = input<string[]>([]);
  readonly actions = input<TemplateRef<unknown> | null>(null);
  readonly messageVide = input('Aucune donnée');

  protected readonly recherche = signal('');
  protected readonly statut = signal('');
  protected readonly source = new MatTableDataSource<Ligne>([]);
  protected readonly colonnesAffichees = computed(() => [
    ...this.colonnes().map((c) => c.cle),
    ...(this.actions() ? ['actions'] : []),
  ]);

  private readonly sort = viewChild(MatSort);
  private readonly paginator = viewChild(MatPaginator);

  constructor() {
    this.source.filterPredicate = (ligne, filtre) => {
      const { texte, statut } = JSON.parse(filtre) as { texte: string; statut: string };
      if (statut && ligne['statut'] !== statut) return false;
      if (!texte) return true;
      return this.colonnes().some((c) => String(ligne[c.cle] ?? '').toLowerCase().includes(texte));
    };
    effect(() => {
      this.source.data = this.donnees() as Ligne[];
    });
    effect(() => {
      this.source.filter = JSON.stringify({ texte: this.recherche().trim().toLowerCase(), statut: this.statut() });
      this.paginator()?.firstPage();
    });
  }

  ngAfterViewInit(): void {
    this.source.sort = this.sort() ?? null;
    this.source.paginator = this.paginator() ?? null;
  }
}
