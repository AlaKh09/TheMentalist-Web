import { latLng } from 'leaflet';

export type Point = { lat: number; lng: number };
export type Trip = {
  coursier: Point;
  simulation: boolean;
  route: Point[];
  secondes: number | null;
};

export const tunis = { lat: 36.8005, lng: 10.1812 };
export function distance(a: Point, b: Point) { return latLng(a).distanceTo(b); }

export function lengthOf(points: Point[]) {
  return points.slice(1).reduce((sum, p, i) => sum + distance(points[i], p), 0);
}

// Interpolation par distance : la vitesse reste régulière entre deux virages.
export function advance(route: Point[], metres: number): Point[] {
  for (let i = 1; i < route.length; i++) {
    const a = route[i - 1], b = route[i], segment = distance(a, b);
    if (metres < segment) {
      const t = metres / segment;
      return [{lat: a.lat + t * (b.lat - a.lat), lng: a.lng + t * (b.lng - a.lng)}, ...route.slice(i)];
    }
    metres -= segment;
  }
  return route.slice(-1);
}

export async function directions(from: Point, to: Point) {
  const path = from.lng + ',' + from.lat + ';' + to.lng + ',' + to.lat;
  const response = await fetch('https://router.project-osrm.org/route/v1/driving/' + path +
    '?overview=full&geometries=geojson&alternatives=false', {signal: AbortSignal.timeout(8000)});
  if (!response.ok) throw new Error('OSRM');
  const result = (await response.json()).routes?.[0];
  const line: [number, number][] = result?.geometry?.coordinates;
  if (!line || line.length < 2 || !Number.isFinite(result.duration)) throw new Error('OSRM');
  const step = Math.ceil(line.length / 1499);
  const route = line.filter((_, i) => i % step === 0 || i === line.length - 1)
    .map(([lng, lat]) => ({lat, lng}));
  return {route, secondes: Math.round(result.duration)};
}
