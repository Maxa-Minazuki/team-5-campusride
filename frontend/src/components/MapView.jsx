import { useEffect } from 'react';
import { CircleMarker, MapContainer, Polyline, TileLayer, Tooltip, useMap, useMapEvents } from 'react-leaflet';
import 'leaflet/dist/leaflet.css';

const ALMATY = [43.2389, 76.8897];
const DEFAULT_ZOOM = 12;
const MINT = '#10b981';
const MINT_DEEP = '#065f46';
const AMBER = '#f59e0b';
const FIT_PADDING = [40, 40];
const MAX_FIT_ZOOM = 15;

function ClickHandler({ onPick }) {
  useMapEvents({
    click(event) {
      onPick?.({ lat: event.latlng.lat, lng: event.latlng.lng });
    },
  });
  return null;
}

/** Re-centres the map when the set of points changes. */
function FitToPoints({ points }) {
  const map = useMap();
  const key = points.map((p) => `${p[0]},${p[1]}`).join('|');
  useEffect(() => {
    if (points.length === 1) map.setView(points[0], Math.max(map.getZoom(), 13));
    if (points.length > 1) map.fitBounds(points, { padding: FIT_PADDING, maxZoom: MAX_FIT_ZOOM });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key, map]);
  return null;
}

/**
 * OpenStreetMap view. Origins are mint, destinations amber; routes are dashed lines.
 *
 * @param routes   [{ id, from: {lat,lng,label}, to: {lat,lng,label}, highlighted }]
 * @param pins     extra single points [{ lat, lng, kind: 'from' | 'to', label }]
 * @param onPick   called with {lat,lng} when the user clicks the map
 */
export function MapView({ routes = [], pins = [], onPick, onRouteClick, className = '', fitTo }) {
  const fitPoints =
    fitTo ??
    [...routes.flatMap((r) => [r.from, r.to]), ...pins].filter(Boolean).map((p) => [p.lat, p.lng]);

  return (
    <div className={`map ${onPick ? 'map--picking' : ''} ${className}`}>
      <MapContainer center={ALMATY} zoom={DEFAULT_ZOOM} scrollWheelZoom className="map__canvas">
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        {onPick && <ClickHandler onPick={onPick} />}
        <FitToPoints points={fitPoints} />
        {routes.map((route) => (
          <RouteLayer key={route.id} route={route} onClick={onRouteClick} />
        ))}
        {pins.map((pin) => (
          <CircleMarker
            key={`${pin.kind}-${pin.lat}-${pin.lng}`}
            center={[pin.lat, pin.lng]}
            radius={9}
            pathOptions={{ color: '#fff', weight: 3, fillColor: pin.kind === 'to' ? AMBER : MINT, fillOpacity: 1 }}
          >
            {pin.label && <Tooltip>{pin.label}</Tooltip>}
          </CircleMarker>
        ))}
      </MapContainer>
    </div>
  );
}

function RouteLayer({ route, onClick }) {
  const weight = route.highlighted ? 5 : 3;
  const handlers = onClick ? { click: () => onClick(route.id) } : undefined;
  return (
    <>
      <Polyline
        positions={[
          [route.from.lat, route.from.lng],
          [route.to.lat, route.to.lng],
        ]}
        pathOptions={{
          color: route.highlighted ? MINT_DEEP : MINT,
          weight,
          dashArray: '2 8',
          lineCap: 'round',
          opacity: route.highlighted ? 1 : 0.6,
        }}
        eventHandlers={handlers}
      />
      <CircleMarker
        center={[route.from.lat, route.from.lng]}
        radius={route.highlighted ? 9 : 7}
        pathOptions={{ color: '#fff', weight: 2, fillColor: MINT, fillOpacity: 1 }}
        eventHandlers={handlers}
      >
        {route.from.label && <Tooltip>{route.from.label}</Tooltip>}
      </CircleMarker>
      <CircleMarker
        center={[route.to.lat, route.to.lng]}
        radius={route.highlighted ? 8 : 6}
        pathOptions={{ color: '#fff', weight: 2, fillColor: AMBER, fillOpacity: 1 }}
        eventHandlers={handlers}
      >
        {route.to.label && <Tooltip>{route.to.label}</Tooltip>}
      </CircleMarker>
    </>
  );
}

export function tripToRoute(trip, highlighted = false) {
  return {
    id: trip.id,
    highlighted,
    from: { lat: trip.origin.lat, lng: trip.origin.lng, label: trip.origin.address },
    to: { lat: trip.destination.lat, lng: trip.destination.lng, label: trip.destination.address },
  };
}
