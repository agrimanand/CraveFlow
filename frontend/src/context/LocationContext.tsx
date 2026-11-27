import { createContext, useContext, type ReactNode } from 'react'

export const SHAHBAD_DEFAULT_PINCODE = '136135'
export const SHAHBAD_CITY = 'Shahbad Markanda'
export const SHAHBAD_DISTRICT = 'Kurukshetra'
export const SHAHBAD_STATE = 'Haryana'
export const SHAHBAD_COUNTRY = 'India'
export const SERVICE_AREA_LABEL = 'Shahbad Markanda, Haryana — 136135'

export interface ServiceAreaInfo {
  city: string
  district: string
  state: string
  country: string
  postalCode: string
  formattedAddress: string
}

interface LocationContextValue {
  serviceArea: ServiceAreaInfo
  location: ServiceAreaInfo
}

const DEFAULT_SERVICE_AREA: ServiceAreaInfo = {
  city: SHAHBAD_CITY,
  district: SHAHBAD_DISTRICT,
  state: SHAHBAD_STATE,
  country: SHAHBAD_COUNTRY,
  postalCode: SHAHBAD_DEFAULT_PINCODE,
  formattedAddress: SERVICE_AREA_LABEL,
}

const LocationContext = createContext<LocationContextValue>({
  serviceArea: DEFAULT_SERVICE_AREA,
  location: DEFAULT_SERVICE_AREA,
})

export function useLocation() {
  return useContext(LocationContext)
}

export function LocationProvider({ children }: { children: ReactNode }) {
  return (
    <LocationContext.Provider
      value={{
        serviceArea: DEFAULT_SERVICE_AREA,
        location: DEFAULT_SERVICE_AREA,
      }}
    >
      {children}
    </LocationContext.Provider>
  )
}
