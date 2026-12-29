import { AfterViewInit, Component, ElementRef, OnDestroy, input, signal, viewChild } from '@angular/core';
import { FormControl, Validators } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import * as L from 'leaflet';

type Point = { lat: number; lng: number };

export function locationControl(lat?: number | null, lng?: number | null) {
  return new FormControl<Point | null>(lat != null && lng != null ? {lat, lng} : null, Validators.required);
}

@Component({
  selector: 'fx-location-picker',
  imports: [MatIconModule],
  template: `
    <div class="title">
      <strong>{{ label() }} *</strong>
      <button type="button" (click)="locate()" [disabled]="pending()">
        <mat-icon>my_location</mat-icon>{{ pending() ? 'Recherche…' : 'Ma position' }}
      </button>
    </div>
    <div #canvas class="picker" [attr.aria-label]="label()" role="region"></div>
    <div class="hint" aria-live="polite">
      @if (control().value; as point) {
        <span>Position enregistrée sur la carte · {{ point.lat.toFixed(5) }}, {{ point.lng.toFixed(5) }}</span>
      } @else {
        <span [class.warn]="control().touched">Placez le repère sur la carte ou utilisez votre position.</span>
      }
      @if (error()) { <span class="warn">{{ error() }}</span> }
    </div>
  `,
  styles: [`
    :host { display:block; width:100%; margin:0 0 1rem; }
    .title,button {display:flex; align-items:center; gap:.45rem; flex-wrap:wrap;}
    .title {justify-content:space-between; margin-bottom:.6rem;}
    button {color:inherit; font:inherit; font-size:.84rem; background:var(--fx-carte-2); border:1px solid var(--fx-bordure); padding:.4rem .85rem; border-radius:2rem; cursor:pointer;}
    mat-icon,.warn {color:var(--fx-rouge-clair);}
    .picker {height:230px; border-radius:12px; cursor:crosshair; isolation:isolate;}
    .hint {font-size:.8rem; margin-top:.45rem; color:var(--fx-texte-2);}
    span {display:block;}
  `],
})
export class LocationPicker implements AfterViewInit, OnDestroy {
  readonly control = input.required<FormControl<Point | null>>();
  readonly label = input.required<string>();
  readonly pending = signal(false);
  readonly error = signal('');
  private readonly canvas = viewChild.required<ElementRef<HTMLElement>>('canvas');
  private map!: L.Map;
  private marker?: L.Marker;
  private observer?: ResizeObserver;
  private sequence = 0;

  ngAfterViewInit() {
    const el = this.canvas().nativeElement;
    const point = this.control().value;
    this.map = L.map(el, {scrollWheelZoom:false}).setView(point ?? [36.8065,10.1815], point ? 16 : 11);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom:19, attribution:'&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(this.map);
    this.map.on('click', (e: L.LeafletMouseEvent) => this.select(e.latlng));
    this.observer = new ResizeObserver(() => this.map.invalidateSize());
    this.observer.observe(el);
    if (point) this.draw(point);
    this.control().valueChanges.subscribe(value => {
      if (value) this.draw(value);
      else { this.marker?.remove(); this.marker = undefined; }
    });
  }

  private draw(p: Point) {
    if (this.marker) { this.marker.setLatLng(p); return; }
    const icon = L.divIcon({className:'fx-location',iconAnchor:[15,30],iconSize:[30,30],
      html:'<div style="height:28px;width:28px;background:#e70013;border:3px solid white;border-radius:50% 50% 0;transform:rotate(45deg);box-shadow:0 2px 6px #0008"></div>'});
    this.marker = L.marker(p,{draggable:true,icon,title:this.label()}).addTo(this.map);
    this.marker.on('dragend', () => this.select(this.marker!.getLatLng()));
  }

  private select(point: L.LatLng) {
    ++this.sequence;
    this.pending.set(false);
    this.error.set('');
    const {lat,lng} = point.wrap();
    const control = this.control();
    control.setValue({lat:+lat.toFixed(6),lng:+lng.toFixed(6)});
    control.markAsDirty();
    control.markAsTouched();
  }

  locate() {
    const request = ++this.sequence;
    const fail = () => {
      if (request !== this.sequence) return;
      this.pending.set(false);
      this.error.set('GPS indisponible. Placez le repère sur la carte.');
    };
    if (!navigator.geolocation || !window.isSecureContext) return fail();
    this.pending.set(true);
    navigator.geolocation.getCurrentPosition(({coords}) => {
      if (request !== this.sequence) return;
      const p = L.latLng(coords.latitude, coords.longitude);
      this.map.setView(p, 17);
      this.select(p);
    }, fail, {enableHighAccuracy:true,timeout:12000});
  }

  ngOnDestroy() {
    ++this.sequence;
    this.observer?.disconnect();
    this.map?.remove();
  }
}
