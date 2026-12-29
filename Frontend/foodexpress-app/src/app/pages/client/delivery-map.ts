import { AfterViewInit, Component, ElementRef, OnDestroy, inject, input, signal, viewChild } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { MatIconModule } from '@angular/material/icon';
import { firstValueFrom, timeout } from 'rxjs';
import * as L from 'leaflet';
import { silencieux } from '../../core/interceptors/http-context';
import { advance, directions, distance, lengthOf, Point, Trip, tunis } from './delivery-route';

interface State {
  restaurant: Point | null;
  destination: Point | null;
  canal: string | null;
  actif: boolean;
  releve: { date: string; trajet: Trip } | null;
}

@Component({
  selector: 'fx-delivery-map',
  host: { '[style.display]': "ready() ? 'block' : 'none'" },
  imports: [MatIconModule],
  templateUrl: './delivery-map.html',
  styleUrl: './delivery-map.scss',
})
export class DeliveryMap implements AfterViewInit, OnDestroy {
  readonly commande = input.required<number>();
  readonly driver = input.required<boolean>();
  readonly origin = input.required<string>();
  readonly address = input.required<string>();
  private readonly http = inject(HttpClient);
  private readonly canvas = viewChild.required<ElementRef<HTMLElement>>('canvas');
  private map!: L.Map;
  private layers!: L.LayerGroup;
  private observer?: ResizeObserver;
  private ws?: WebSocket;
  private poll?: number;
  private watch?: number;
  private interval?: number;
  private epoch = 0;
  private destroyed = false;
  private reading = false;
  private writing = false;
  private fitted = false;
  private latest?: Point;
  private errorTiles = 0;
  readonly ready = signal(false);
  readonly busy = signal(false);
  readonly mode = signal<'gps' | 'demo' | null>(null);
  readonly trip = signal<Trip | null>(null);
  readonly issue = signal('');
  readonly offline = signal(false);
  private local?: Point;
  private located = false;
  readonly restaurant = signal<Point | null>(null);
  readonly destination = signal<Point | null>(null);
  readonly km = signal('');
  readonly eta = signal('');
  readonly stamp = signal('');
  private get url() { return '/api/livraisons/commande/' + this.commande() + '/position'; }

  ngAfterViewInit() {
    const el = this.canvas().nativeElement;
    this.map = L.map(el, {scrollWheelZoom: false, zoomControl: false}).setView(tunis, 14);
    L.control.zoom({position:'bottomright'}).addTo(this.map);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19, attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
    }).on('tileerror', () => { if (++this.errorTiles >= 3) this.offline.set(true); })
      .on('tileload', () => { this.errorTiles = 0; this.offline.set(false); }).addTo(this.map);
    this.layers = L.layerGroup().addTo(this.map);
    this.observer = new ResizeObserver(() => this.map.invalidateSize());
    this.observer.observe(el);
    void this.read();
    this.poll = window.setInterval(() => {
      if (this.ws?.readyState === WebSocket.OPEN) this.ws.send(this.channel);
      void this.read();
    }, 10000);
  }

  private channel = '';
  private connect(channel: string) {
    if (this.channel === channel && this.ws && this.ws.readyState < WebSocket.CLOSING) return;
    this.ws?.close();
    this.channel = channel;
    const ws = new WebSocket(location.origin.replace(/^http/, 'ws') + '/ws/suivi');
    this.ws = ws;
    ws.onopen = () => ws.send(channel);
    ws.onmessage = () => { if (!this.mode()) void this.read(); };
  }

  private async read() {
    if (this.reading || this.destroyed) return;
    this.reading = true;
    const epoch = this.epoch;
    try {
      const state = await firstValueFrom(this.http.get<State>(this.url, silencieux()).pipe(timeout(8000)));
      if (this.destroyed || epoch !== this.epoch) return;
      this.ready.set(state.actif);
      if (!state.actif) {
        this.release();
        this.ws?.close();
        this.show(null);
        return;
      }
      const first = !this.restaurant() && state.restaurant;
      this.restaurant.set(state.restaurant);
      this.destination.set(state.destination);
      if (first) requestAnimationFrame(() => { if (!this.destroyed) this.fit(); });
      if (this.driver() && !this.located && !this.mode() && !state.releve) this.preview();
      if (state.canal && !this.driver()) this.connect(state.canal);
      if (!this.mode()) this.show(state.releve?.trajet ?? null, state.releve?.date);
      if (this.issue() === 'Suivi indisponible. Nouvelle tentative en cours…') this.issue.set('');
    } catch {
      if (!this.destroyed) {
        this.issue.set('Suivi indisponible. Nouvelle tentative en cours…');
        if (!this.mode()) this.show(null);
      }
    } finally { this.reading = false; }
  }

  private preview() {
    this.located = true;
    navigator.geolocation?.getCurrentPosition(({coords}) => {
      if (this.destroyed || !this.ready() || this.mode()) return;
      this.local = {lat:coords.latitude, lng:coords.longitude};
      this.draw();
      this.fit();
    }, () => {}, {enableHighAccuracy:true,timeout:12000});
  }

  private show(trip: Trip | null, date?: string) {
    this.trip.set(trip);
    this.stamp.set(date ? new Date(date).toLocaleTimeString('fr-FR') : '');
    this.km.set('');
    this.eta.set('');
    const end = this.destination();
    if (trip && end) {
      const m = trip.route.length ? lengthOf(trip.route) : distance(trip.coursier, end);
      this.km.set(m < 1000 ? Math.round(m) + ' m' : (m / 1000).toFixed(1).replace('.', ',') + ' km');
      if (trip.secondes != null) this.eta.set(m < 15 ? 'Arrivée' : Math.max(1, Math.ceil(trip.secondes / 60)) + ' min');
    }
    this.draw();
    if (trip && !this.fitted) { this.fit(); this.fitted = true; }
    if (!trip) this.fitted = false;
  }

  private draw() {
    this.layers.clearLayers();
    const t = this.trip();
    const start = this.restaurant();
    const end = this.destination();
    const pin = (point: Point | null, icon: string, name: string, color: string) => {
      if (!point) return;
      const html = '<span class="material-icons" style="display:grid;place-items:center;width:34px;height:34px;border:3px solid white;border-radius:50%;box-shadow:0 2px 9px #0006;background:' + color + ';color:white;font-size:20px">' + icon + '</span>';
      L.marker(point, {title:name, alt:name, icon:L.divIcon({html, className:'fx-pin', iconSize:[34,34]})})
        .bindTooltip(name).addTo(this.layers);
    };
    if (t && t.route.length > 1) {
      L.polyline(t.route, {weight:8, color:'#fff', opacity:0.9}).addTo(this.layers);
      L.polyline(t.route, {weight:5, color:'#dc001b'}).addTo(this.layers);
    } else if (end && (t || start)) {
      L.polyline([t?.coursier ?? start!, end], {color:'#aa1732', dashArray:'5 8'}).addTo(this.layers);
    }
    pin(start,'storefront','Restaurant','#262333');
    pin(end,'home','Destination','#b80017');
    pin(t?.coursier ?? this.local ?? null,'delivery_dining','Livreur','#006957');
  }

  fit() {
    const t = this.trip();
    const points = [this.restaurant(),this.destination(),t?.coursier ?? this.local,...(t?.route ?? [])]
      .filter((p): p is Point => !!p);
    if (points.length) this.map.fitBounds(L.latLngBounds(points), {padding:[40,40],maxZoom:16});
    else this.map.setView(tunis,14);
  }

  private async publish(t: Trip) {
    if (this.writing || !this.mode() || this.destroyed) return;
    const epoch = this.epoch;
    this.writing = true;
    try {
      const state = await firstValueFrom(this.http.put<State>(this.url, t, silencieux()).pipe(timeout(8500)));
      if (epoch === this.epoch) this.show(t, state.releve?.date);
    } catch {
      if (epoch === this.epoch) {
        this.release();
        this.show(null);
        this.issue.set('Partage interrompu. Vérifiez la connexion et le statut de la livraison.');
      }
    } finally { this.writing = false; }
  }

  async simulate() {
    const restaurant = this.restaurant(), destination = this.destination();
    if (!restaurant || !destination) return;
    const epoch = ++this.epoch;
    this.issue.set('');
    this.busy.set(true);
    let route = [restaurant, destination], secondes: number | null = null;
    try {
      const result = await directions(restaurant, destination);
      route = result.route;
      secondes = result.secondes;
    } catch { this.issue.set('OSRM indisponible. Simulation en ligne droite.'); }
    this.busy.set(false);
    if (epoch !== this.epoch || this.destroyed) return;
    this.mode.set('demo');
    this.fitted = false;
    const total = lengthOf(route);
    const start = Date.now();
    const tick = () => {
      const percent = Math.min(1, (Date.now() - start) / 90000);
      const path = advance(route, total * percent);
      void this.publish({ simulation:true, coursier:path[0],
        route:secondes == null ? [] : path, secondes:secondes == null ? null : Math.round(secondes * (1-percent)) });

    };
    tick();
    this.interval = window.setInterval(() => {
      if (Date.now() - start > 94000) { this.release(); return; }
      tick();
    }, 2000);
  }

  gps() {
    if (!navigator.geolocation || !window.isSecureContext) {
      this.issue.set('Le GPS nécessite HTTPS ou localhost.');
      return;
    }
    this.issue.set('');
    this.mode.set('gps');
    this.fitted = false;
    const epoch = ++this.epoch;
    this.watch = navigator.geolocation.watchPosition(({coords}) => {
      if (this.epoch !== epoch) return;
      this.latest = {lat:coords.latitude, lng:coords.longitude};
      this.local = this.latest;
      if (!this.trip()) this.sendGps();
    }, () => {
      if (this.epoch !== epoch) return;
      void this.stop();
      this.issue.set('Position indisponible. Vérifiez les autorisations GPS du navigateur.');
    }, {enableHighAccuracy:true, timeout:20000, maximumAge:5000});
    this.interval = window.setInterval(() => this.sendGps(), 5000);
  }

  private sendGps() {
    if (!this.latest || this.mode() !== 'gps') return;
    const old = this.trip();
    let route: Point[] = [], secondes = null;
    if (old && !old.simulation && old.route.length && old.secondes != null) {
      const nearest = old.route.reduce((a,b) => distance(this.latest!,a) < distance(this.latest!,b) ? a : b);
      if (distance(this.latest, nearest) < 250) {
        route = [this.latest, ...old.route.slice(Math.max(1,old.route.indexOf(nearest)))];
        secondes = Math.round(old.secondes * lengthOf(route) / Math.max(1,lengthOf(old.route)));
      }
    }
    void this.publish({coursier:this.latest, simulation:false, route, secondes});
  }

  async routeGps() {
    const epoch = this.epoch;
    if (!this.latest || !this.destination()) return;
    this.busy.set(true);
    this.issue.set('');
    try {
      const result = await directions(this.latest, this.destination()!);
      if (this.epoch === epoch && this.trip()) await this.publish({...this.trip()!, ...result});
    } catch { this.issue.set('Calcul impossible. Distance à vol d’oiseau.'); }
    finally { this.busy.set(false); }
  }

  private release() {
    this.epoch++;
    if (this.watch !== undefined) navigator.geolocation.clearWatch(this.watch);
    this.watch = undefined;
    this.latest = undefined;
    window.clearInterval(this.interval);
    this.mode.set(null);
  }

  async stop() {
    this.release();
    this.show(null);
    this.busy.set(true);
    try {
      await firstValueFrom(this.http.delete(this.url, silencieux()).pipe(timeout(8000)));
    } catch { this.issue.set('Position masquée automatiquement après 60 secondes sans mise à jour.'); }
    finally { this.busy.set(false); }
  }

  ngOnDestroy() {
    this.destroyed = true;
    if (this.mode()) void this.stop();
    else this.release();
    this.ws?.close();
    window.clearInterval(this.poll);
    this.observer?.disconnect();
    this.map?.remove();
  }
}
