import { HttpClient } from '@angular/common/http';
import { Component, effect, inject, input, signal } from '@angular/core';

/** Image lue et enregistrée via `url` ; réduite à 600 px avant envoi. */
@Component({
  selector: 'fx-image',
  template: `
    @if (image()) {
      <img [src]="image()" alt="" [style.width.px]="taille()" [style.height.px]="taille()" />
    }
    @if (modifiable()) {
      <label>
        📷 {{ image() ? 'Changer' : 'Ajouter une image' }}
        <input type="file" accept="image/png,image/jpeg" hidden (change)="choisir($event)" />
      </label>
    }
  `,
  styles: `
    :host { display: inline-flex; flex-direction: column; align-items: center; gap: 0.25rem; }
    img { object-fit: cover; border-radius: 8px; }
    label { cursor: pointer; font-size: 0.8rem; text-decoration: underline; }
  `,
})
export class ImageFx {
  private readonly http = inject(HttpClient);
  readonly url = input.required<string>();
  readonly modifiable = input(false);
  readonly taille = input(72);
  protected readonly image = signal('');

  constructor() {
    effect(() => {
      this.http.get<{ image: string }>(this.url()).subscribe({ next: (r) => this.image.set(r.image), error: () => {} });
    });
  }

  protected async choisir(e: Event): Promise<void> {
    const champ = e.target as HTMLInputElement;
    const fichier = champ.files?.[0];
    if (!fichier) return;
    const image = await reduire(fichier);
    this.http.put(this.url(), { image }).subscribe(() => this.image.set(image));
    champ.value = '';
  }
}

export async function reduire(fichier: File): Promise<string> {
  const bitmap = await createImageBitmap(fichier);
  const echelle = Math.min(1, 600 / Math.max(bitmap.width, bitmap.height));
  const toile = document.createElement('canvas');
  toile.width = Math.round(bitmap.width * echelle);
  toile.height = Math.round(bitmap.height * echelle);
  toile.getContext('2d')!.drawImage(bitmap, 0, 0, toile.width, toile.height);
  return toile.toDataURL('image/jpeg', 0.8);
}
