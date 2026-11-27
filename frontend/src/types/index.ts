// ─── CraveFlow Type Definitions ───

export type ThemeMode = 'light' | 'dark' | 'system'

export interface User {
  id?: string;
  userId?: string;
  name: string;
  email: string;
  role: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
  // Legacy alias for backward compat (some code uses .last)
  last?: boolean;
}

export interface RestaurantResponse {
  id: string;
  name: string;
  description: string;
  logo: string;
  coverImage: string;
  rating: number;
  reviewCount: number;
  deliveryFee: number;
  estimatedDeliveryMin: number;
  estimatedDeliveryMax: number;
  distance: number;
  priceRange: string;
  isOpen: boolean;
  isVegetarian: boolean;
  categories: string[];
  hasOffer: boolean;
  offerText: string;
  address?: string;
  serviceableLocalities?: string;
}

export interface RestaurantDetailResponse extends RestaurantResponse {
  address: string;
  openingHours: string;
  phone: string;
}

export interface FoodItemResponse {
  id: string;
  name: string;
  description: string;
  image: string;
  price: number;
  isVegetarian: boolean;
  isBestseller: boolean;
  rating: number;
  isAvailable: boolean;
}

export interface CustomizationOptionResponse {
  id: string;
  name: string;
  price: number;
}

export interface CustomizationResponse {
  id: string;
  name: string;
  type: string;
  required: boolean;
  options: CustomizationOptionResponse[];
}

export interface FoodItemDetailResponse extends FoodItemResponse {
  categoryId: string;
  categoryName: string;
  restaurantId: string;
  restaurantName: string;
  ingredients: string[];
  customizations: CustomizationResponse[];
}

export interface MenuCategoryResponse {
  id: string;
  name: string;
  description: string;
  image: string;
  displayOrder: number;
  items: FoodItemResponse[];
}

export interface MenuResponse {
  restaurantId: string;
  totalItems: number;
  categories: MenuCategoryResponse[];
}

export interface CartItemResponse {
  id: string; // The cart item ID
  foodItemId: string;
  foodItemName: string;
  foodItemImage?: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
  // Optional aliases for compatibility
  name?: string;
  price?: number;
  itemTotal?: number;
}

export interface CartResponse {
  cartId: string;
  restaurantId: string;
  restaurantName: string;
  items: CartItemResponse[];
  total: number;
}

export interface AddressResponseDto {
  id: string;
  label: string;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  postalCode: string;
  latitude?: number;
  longitude?: number;
  isDefault: boolean;
}

export interface DeliveryPartnerSummaryDto {
  id: string;
  name: string;
  phone?: string;
  vehicleType?: string;
  vehicleNumber?: string;
  rating: number;
}

export type OrderStatus =
  | 'PLACED'
  | 'CONFIRMED'
  | 'PREPARING'
  | 'READY_FOR_PICKUP'
  | 'OUT_FOR_DELIVERY'
  | 'DELIVERED'
  | 'CANCELLED'
  | string;

export interface DeliveryTrackingResponseDto {
  orderId: string;
  trackingId: string;
  id?: string;
  latitude?: number;
  longitude?: number;
  deliveryStatus: string;
  orderStatus: string;
  restaurantLat?: number;
  restaurantLng?: number;
  deliveryLat?: number;
  deliveryLng?: number;
  estimatedArrivalMinutes?: number;
  lastUpdatedAt: string;
  deliveryPartner?: DeliveryPartnerSummaryDto;
  restaurantName?: string;
  restaurantAddress?: string;
  deliveryAddress?: string;
}

export interface OrderItemResponseDto {
  id: string;
  foodItemId: string;
  foodName: string;
  quantity: number;
  unitPrice: number;
  totalPrice: number;
}

export interface OrderSummaryResponseDto {
  id: string;
  customerId: string;
  customerName: string;
  restaurantId: string;
  restaurantName: string;
  status: string;
  totalItems: number;
  totalAmount: number;
  placedAt: string;
}

export interface OrderResponseDto {
  id: string;
  customerId: string;
  customerName: string;
  customerEmail: string;
  customerPhone: string;
  restaurantId: string;
  restaurantName: string;
  deliveryAddressId: string;
  deliveryAddress: string;
  status: string;
  subtotal: number;
  deliveryFee: number;
  tax: number;
  discount: number;
  totalAmount: number;
  specialInstructions: string;
  placedAt: string;
  confirmedAt?: string;
  preparingAt?: string;
  readyForPickupAt?: string;
  dispatchedAt?: string;
  deliveredAt?: string;
  cancelledAt?: string;
  paymentMethod?: string;
  paymentStatus?: string;
  transactionReference?: string;
  items: OrderItemResponseDto[];
  createdAt: string;
  updatedAt: string;
}

export interface RestaurantDashboardStatsDto {
  totalOrders: number;
  todayOrders: number;
  placedOrders: number;
  confirmedOrders: number;
  preparingOrders: number;
  readyForPickupOrders: number;
  outForDeliveryOrders: number;
  deliveredOrders: number;
  cancelledOrders: number;
  totalRevenue: number;
  restaurantId?: string;
  restaurantName: string;
}

export interface RestaurantSummaryDto {
  id: string;
  name: string;
  address: string;
  isOpen: boolean;
  isActive: boolean;
  ownerEmail?: string;
}

// Component variant types
export type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger' | 'outline'
export type ButtonSize = 'sm' | 'md' | 'lg'
export type BadgeVariant = 'default' | 'primary' | 'success' | 'warning' | 'error' | 'info'
export type BadgeSize = 'sm' | 'md'

export interface FavoriteResponseDto {
  id: string;
  restaurantId: string;
  restaurantName: string;
  restaurantLogo: string;
  restaurantRating: number;
  restaurantReviewCount: number;
  deliveryFee: number;
  isOpen: boolean;
  categories: string[];
  addedAt: string;
}

export type PaymentMethodType = 'UPI' | 'CARD' | 'CASH_ON_DELIVERY';
export type PaymentStatusType = 'PENDING' | 'SUCCESS' | 'FAILED' | 'REFUNDED';

export interface PaymentRequestDto {
  orderId: string;
  method: PaymentMethodType;
  amount: number;
  transactionReference?: string;
}

export interface PaymentResponseDto {
  id: string;
  orderId: string;
  method: PaymentMethodType;
  amount: number;
  status: PaymentStatusType;
  transactionReference?: string;
  createdAt: string;
  updatedAt: string;
}

export interface RazorpayOrderResponse {
  razorpayOrderId: string;
  keyId: string;
  amount: number;
  currency: string;
  orderId: string;
}

export interface RazorpayVerifyRequest {
  orderId: string;
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}

export interface ReviewResponseDto {
  id: string;
  orderId: string;
  customerId: string;
  customerName: string;
  restaurantId: string;
  restaurantName: string;
  rating: number;
  comment?: string;
  createdAt: string;
  updatedAt?: string;
}

export interface AdminDashboardResponseDto {
  totalRestaurants: number;
  totalOrders: number;
  totalUsers: number;
  totalDeliveryPartners: number;
  totalRevenue: number;
  recentOrders: OrderSummaryResponseDto[];
}
