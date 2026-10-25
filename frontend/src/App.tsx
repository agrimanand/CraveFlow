import { BrowserRouter, Routes, Route } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AnimatePresence } from 'framer-motion'
import { ThemeProvider } from '@/hooks'
import { ToastProvider } from '@/components/ui'
import { AuthProvider } from '@/context/AuthContext'
import { CartProvider } from '@/context/CartContext'
import { LocationProvider } from '@/context/LocationContext'
import { MainLayout } from '@/layouts'
import {
  Home,
  Login,
  Register,
  Restaurants,
  RestaurantDetail,
  Cart,
  Checkout,
  Orders,
  OrderTrack,
  Profile,
  RestaurantDashboard,
  DeliveryDashboard,
  Admin,
  NotFound,
} from '@/pages'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      staleTime: 5 * 60 * 1000,
      refetchOnWindowFocus: false,
    },
  },
})

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <ThemeProvider>
        <ToastProvider>
          <AuthProvider>
            <LocationProvider>
              <CartProvider>
                <BrowserRouter>
                <AnimatePresence mode="wait">
                  <Routes>
                    <Route element={<MainLayout />}>
                      <Route path="/" element={<Home />} />
                      <Route path="/login" element={<Login />} />
                      <Route path="/register" element={<Register />} />
                      <Route path="/restaurants" element={<Restaurants />} />
                      <Route path="/restaurant/:id" element={<RestaurantDetail />} />
                      <Route path="/cart" element={<Cart />} />
                      <Route path="/checkout" element={<Checkout />} />
                      <Route path="/orders" element={<Orders />} />
                      <Route path="/orders/:id/track" element={<OrderTrack />} />
                      <Route path="/profile" element={<Profile />} />
                      <Route path="/restaurant-dashboard" element={<RestaurantDashboard />} />
                      <Route path="/delivery-dashboard" element={<DeliveryDashboard />} />
                      <Route path="/admin" element={<Admin />} />
                      <Route path="*" element={<NotFound />} />
                    </Route>
                  </Routes>
                </AnimatePresence>
              </BrowserRouter>
              </CartProvider>
            </LocationProvider>
          </AuthProvider>
        </ToastProvider>
      </ThemeProvider>
    </QueryClientProvider>
  )
}
