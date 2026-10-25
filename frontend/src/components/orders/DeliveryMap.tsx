import { useEffect, useState } from 'react'
import { MapContainer, TileLayer, Marker, Polyline } from 'react-leaflet'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { Truck, Home, Store } from 'lucide-react'
import { renderToStaticMarkup } from 'react-dom/server'
import type { DeliveryTrackingResponseDto } from '@/types'

// Fix default leaflet icon issue
delete (L.Icon.Default.prototype as any)._getIconUrl
L.Icon.Default.mergeOptions({
  iconRetinaUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-icon-2x.png',
  iconUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-icon.png',
  shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-shadow.png',
})

const createCustomIcon = (icon: React.ReactElement, colorClass: string) => {
  const markup = renderToStaticMarkup(
    <div className={`w-10 h-10 rounded-full flex items-center justify-center shadow-lg border-2 border-white ${colorClass}`}>
      {icon}
    </div>
  )
  return L.divIcon({
    html: markup,
    className: 'bg-transparent',
    iconSize: [40, 40],
    iconAnchor: [20, 20],
  })
}

const DriverIcon = createCustomIcon(<Truck size={20} className="text-white" />, 'bg-primary-600')
const HomeIcon = createCustomIcon(<Home size={20} className="text-white" />, 'bg-success-600')
const StoreIcon = createCustomIcon(<Store size={20} className="text-white" />, 'bg-[var(--surface-brand)]')

interface DeliveryMapProps {
  trackingData: DeliveryTrackingResponseDto
}

export function DeliveryMap({ trackingData }: DeliveryMapProps) {
  const [map, setMap] = useState<L.Map | null>(null)

  const hasDriver = trackingData.latitude != null && trackingData.longitude != null
  const driverPos: [number, number] | null = hasDriver ? [trackingData.latitude!, trackingData.longitude!] : null
  
  const hasStore = trackingData.restaurantLat != null && trackingData.restaurantLng != null
  const storePos: [number, number] | null = hasStore ? [trackingData.restaurantLat!, trackingData.restaurantLng!] : null
  
  const hasHome = trackingData.deliveryLat != null && trackingData.deliveryLng != null
  const homePos: [number, number] | null = hasHome ? [trackingData.deliveryLat!, trackingData.deliveryLng!] : null

  // Ensure all points are visible
  useEffect(() => {
    if (!map) return
    
    const bounds = new L.LatLngBounds([])
    if (driverPos) bounds.extend(driverPos)
    if (storePos) bounds.extend(storePos)
    if (homePos) bounds.extend(homePos)
    
    if (bounds.isValid()) {
      map.fitBounds(bounds, { padding: [50, 50], maxZoom: 16 })
    }
  }, [map, trackingData])

  const defaultCenter: [number, number] = storePos || homePos || driverPos || [20.5937, 78.9629]

  return (
    <div className="w-full h-[400px] rounded-2xl overflow-hidden shadow-sm border border-[var(--border-primary)] relative z-0">
      <MapContainer
        center={defaultCenter}
        zoom={13}
        className="w-full h-full"
        ref={setMap}
        zoomControl={false}
      >
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
          url="https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png"
        />

        {storePos && <Marker position={storePos} icon={StoreIcon} />}
        {homePos && <Marker position={homePos} icon={HomeIcon} />}
        {driverPos && <Marker position={driverPos} icon={DriverIcon} />}

        {/* Draw a simple line if routing API is not available */}
        {driverPos && homePos && ['PICKED_UP', 'OUT_FOR_DELIVERY'].includes(trackingData.deliveryStatus) && (
          <Polyline 
            positions={[driverPos, homePos]} 
            color="#E11D48" // primary color
            weight={4}
            dashArray="10, 10"
            opacity={0.6}
          />
        )}
      </MapContainer>
    </div>
  )
}
