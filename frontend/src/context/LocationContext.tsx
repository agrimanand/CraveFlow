import { createContext, useContext, useState, type ReactNode } from 'react'

export interface LocationState {
  lat: number
  lng: number
  addressText: string
}

interface LocationContextValue {
  location: LocationState | null
  setLocation: (location: LocationState | null) => void
  isLocating: boolean
  requestCurrentLocation: () => Promise<void>
}

const LocationContext = createContext<LocationContextValue | null>(null)

export function useLocation() {
  const context = useContext(LocationContext)
  if (!context) {
    throw new Error('useLocation must be used within a LocationProvider')
  }
  return context
}

export function LocationProvider({ children }: { children: ReactNode }) {
  const [location, setLocationState] = useState<LocationState | null>(() => {
    const saved = localStorage.getItem('craveflow_location')
    if (saved) {
      try {
        return JSON.parse(saved)
      } catch (e) {
        return null
      }
    }
    // Default fallback to center of Bangalore if nothing set
    return {
      lat: 12.9716,
      lng: 77.5946,
      addressText: 'Bangalore, Karnataka'
    }
  })
  const [isLocating, setIsLocating] = useState(false)

  const setLocation = (newLocation: LocationState | null) => {
    setLocationState(newLocation)
    if (newLocation) {
      localStorage.setItem('craveflow_location', JSON.stringify(newLocation))
    } else {
      localStorage.removeItem('craveflow_location')
    }
  }

  const requestCurrentLocation = async () => {
    setIsLocating(true)
    return new Promise<void>((resolve, reject) => {
      if (!navigator.geolocation) {
        setIsLocating(false)
        reject(new Error('Geolocation is not supported by your browser'))
        return
      }

      navigator.geolocation.getCurrentPosition(
        (position) => {
          setLocation({
            lat: position.coords.latitude,
            lng: position.coords.longitude,
            addressText: 'Current Location'
          })
          setIsLocating(false)
          resolve()
        },
        (error) => {
          setIsLocating(false)
          reject(error)
        }
      )
    })
  }

  return (
    <LocationContext.Provider value={{ location, setLocation, isLocating, requestCurrentLocation }}>
      {children}
    </LocationContext.Provider>
  )
}
