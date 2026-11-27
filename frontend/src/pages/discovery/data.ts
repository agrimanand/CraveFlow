export interface RestaurantData {
  id: string
  name: string
  description: string
  image: string
  cuisine: string
  rating: number
  reviewCount: number
  deliveryTime: string
  deliveryTimeMin: number
  deliveryFee: number
  distance: number
  priceRange: '₹' | '₹₹' | '₹₹₹' | '₹₹₹₹'
  isVegetarian: boolean
  hasOffer: boolean
  offerText: string
  categories: string[]
  popularDishes: string[]
}

export const restaurants: RestaurantData[] = [
  {
    id: 'the-burger-house',
    name: 'The Burger House',
    description: 'Juicy handcrafted burgers with premium toppings and fresh sides.',
    image: 'https://images.unsplash.com/photo-1571091718767-18b5b1457add?w=600&h=400&fit=crop&q=80',
    cuisine: 'American • Burgers',
    rating: 4.8,
    reviewCount: 2400,
    deliveryTime: '25–30 min',
    deliveryTimeMin: 25,
    deliveryFee: 30,
    distance: 1.8,
    priceRange: '₹₹',
    isVegetarian: false,
    hasOffer: true,
    offerText: '20% OFF up to ₹100',
    categories: ['Burgers'],
    popularDishes: ['Classic Smash Burger', 'Truffle Fries', 'BBQ Bacon Stack'],
  },
  {
    id: 'sakura-sushi',
    name: 'Sakura Sushi',
    description: 'Authentic Japanese sushi and sashimi prepared by trained chefs.',
    image: 'https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=600&h=400&fit=crop&q=80',
    cuisine: 'Japanese • Sushi',
    rating: 4.9,
    reviewCount: 1800,
    deliveryTime: '30–35 min',
    deliveryTimeMin: 30,
    deliveryFee: 50,
    distance: 2.1,
    priceRange: '₹₹₹',
    isVegetarian: false,
    hasOffer: false,
    offerText: '',
    categories: ['Sushi'],
    popularDishes: ['Dragon Roll', 'Salmon Sashimi', 'Miso Soup'],
  },
  {
    id: 'pizza-napoli',
    name: 'Pizza Napoli',
    description: 'Wood-fired Neapolitan pizzas with hand-stretched dough and imported cheese.',
    image: 'https://images.unsplash.com/photo-1574071318508-1cdbab80d002?w=600&h=400&fit=crop&q=80',
    cuisine: 'Italian • Pizza',
    rating: 4.7,
    reviewCount: 3200,
    deliveryTime: '20–25 min',
    deliveryTimeMin: 20,
    deliveryFee: 25,
    distance: 0.8,
    priceRange: '₹₹',
    isVegetarian: false,
    hasOffer: true,
    offerText: 'Buy 1 Get 1 Free',
    categories: ['Pizza'],
    popularDishes: ['Margherita', 'Pepperoni Supreme', 'Garlic Bread'],
  },
  {
    id: 'green-bowl',
    name: 'Green Bowl',
    description: 'Fresh, organic salads and smoothie bowls for the health-conscious.',
    image: 'https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=600&h=400&fit=crop&q=80',
    cuisine: 'Healthy • Salads',
    rating: 4.6,
    reviewCount: 980,
    deliveryTime: '15–20 min',
    deliveryTimeMin: 15,
    deliveryFee: 20,
    distance: 0.5,
    priceRange: '₹',
    isVegetarian: true,
    hasOffer: false,
    offerText: '',
    categories: ['Healthy'],
    popularDishes: ['Avocado Power Bowl', 'Quinoa Salad', 'Berry Smoothie'],
  },
  {
    id: 'spice-route',
    name: 'Spice Route',
    description: 'Rich North Indian curries and tandoori specialties cooked in clay ovens.',
    image: 'https://images.unsplash.com/photo-1585937421612-70a008356fbe?w=600&h=400&fit=crop&q=80',
    cuisine: 'Indian • North Indian',
    rating: 4.5,
    reviewCount: 4100,
    deliveryTime: '30–40 min',
    deliveryTimeMin: 30,
    deliveryFee: 35,
    distance: 2.5,
    priceRange: '₹₹',
    isVegetarian: false,
    hasOffer: true,
    offerText: '₹75 OFF on ₹500+',
    categories: ['Indian'],
    popularDishes: ['Butter Chicken', 'Dal Makhani', 'Garlic Naan'],
  },
  {
    id: 'taco-loco',
    name: 'Taco Loco',
    description: 'Street-style Mexican tacos and burritos with bold flavors.',
    image: 'https://images.unsplash.com/photo-1565299585323-38d6b0865b47?w=600&h=400&fit=crop&q=80',
    cuisine: 'Mexican • Tacos',
    rating: 4.4,
    reviewCount: 1500,
    deliveryTime: '25–30 min',
    deliveryTimeMin: 25,
    deliveryFee: 30,
    distance: 1.6,
    priceRange: '₹₹',
    isVegetarian: false,
    hasOffer: false,
    offerText: '',
    categories: ['Mexican'],
    popularDishes: ['Chicken Tacos', 'Loaded Burrito', 'Churros'],
  },
  {
    id: 'wok-and-roll',
    name: 'Wok & Roll',
    description: 'Stir-fried noodles, dim sums, and authentic Asian street food.',
    image: 'https://images.unsplash.com/photo-1569718212165-3a8278d5f624?w=600&h=400&fit=crop&q=80',
    cuisine: 'Asian • Chinese',
    rating: 4.3,
    reviewCount: 2700,
    deliveryTime: '20–30 min',
    deliveryTimeMin: 20,
    deliveryFee: 25,
    distance: 1.2,
    priceRange: '₹₹',
    isVegetarian: false,
    hasOffer: true,
    offerText: 'Flat ₹50 OFF',
    categories: ['Asian'],
    popularDishes: ['Hakka Noodles', 'Chicken Dim Sum', 'Manchurian'],
  },
  {
    id: 'dessert-lab',
    name: 'Dessert Lab',
    description: 'Artisan desserts, gelato, and freshly baked pastries.',
    image: 'https://images.unsplash.com/photo-1551024601-bec78aea704b?w=600&h=400&fit=crop&q=80',
    cuisine: 'Desserts • Bakery',
    rating: 4.7,
    reviewCount: 1100,
    deliveryTime: '20–25 min',
    deliveryTimeMin: 20,
    deliveryFee: 30,
    distance: 1.4,
    priceRange: '₹₹',
    isVegetarian: true,
    hasOffer: false,
    offerText: '',
    categories: ['Desserts'],
    popularDishes: ['Chocolate Lava Cake', 'Tiramisu', 'Belgian Waffle'],
  },
  {
    id: 'brew-and-bite',
    name: 'Brew & Bite',
    description: 'Specialty coffees, cold brews, and café-style snacks.',
    image: 'https://images.unsplash.com/photo-1509042239860-f550ce710b93?w=600&h=400&fit=crop&q=80',
    cuisine: 'Café • Coffee',
    rating: 4.6,
    reviewCount: 860,
    deliveryTime: '15–20 min',
    deliveryTimeMin: 15,
    deliveryFee: 20,
    distance: 0.6,
    priceRange: '₹',
    isVegetarian: true,
    hasOffer: true,
    offerText: 'Free delivery',
    categories: ['Coffee'],
    popularDishes: ['Cold Brew', 'Cappuccino', 'Avocado Toast'],
  },
  {
    id: 'royal-biryani',
    name: 'Royal Biryani House',
    description: 'Dum-cooked Hyderabadi biryanis with slow-marinated meats and aromatic rice.',
    image: 'https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?w=600&h=400&fit=crop&q=80',
    cuisine: 'Indian • Biryani',
    rating: 4.8,
    reviewCount: 5200,
    deliveryTime: '35–45 min',
    deliveryTimeMin: 35,
    deliveryFee: 40,
    distance: 3.2,
    priceRange: '₹₹',
    isVegetarian: false,
    hasOffer: true,
    offerText: '30% OFF up to ₹150',
    categories: ['Indian'],
    popularDishes: ['Chicken Dum Biryani', 'Mutton Biryani', 'Raita'],
  },
  {
    id: 'the-salad-story',
    name: 'The Salad Story',
    description: 'Build-your-own gourmet salads with premium dressings and proteins.',
    image: 'https://images.unsplash.com/photo-1540420773420-3366772f4999?w=600&h=400&fit=crop&q=80',
    cuisine: 'Healthy • Salads',
    rating: 4.4,
    reviewCount: 650,
    deliveryTime: '15–25 min',
    deliveryTimeMin: 15,
    deliveryFee: 15,
    distance: 0.9,
    priceRange: '₹',
    isVegetarian: true,
    hasOffer: false,
    offerText: '',
    categories: ['Healthy'],
    popularDishes: ['Caesar Salad', 'Greek Salad', 'Protein Bowl'],
  },
  {
    id: 'pind-punjab',
    name: 'Pind Punjab',
    description: 'Hearty Punjabi dhaba-style food with generous portions and butter.',
    image: 'https://images.unsplash.com/photo-1596797038530-2c107229654b?w=600&h=400&fit=crop&q=80',
    cuisine: 'Indian • Punjabi',
    rating: 4.3,
    reviewCount: 3400,
    deliveryTime: '30–35 min',
    deliveryTimeMin: 30,
    deliveryFee: 30,
    distance: 2.8,
    priceRange: '₹₹',
    isVegetarian: false,
    hasOffer: false,
    offerText: '',
    categories: ['Indian'],
    popularDishes: ['Paneer Tikka', 'Chole Bhature', 'Lassi'],
  },
  {
    id: 'fired-up-pizza',
    name: 'Fired Up Pizza',
    description: 'Gourmet thin-crust pizzas with creative topping combinations.',
    image: 'https://images.unsplash.com/photo-1513104890138-7c749659a591?w=600&h=400&fit=crop&q=80',
    cuisine: 'Italian • Pizza',
    rating: 4.5,
    reviewCount: 1900,
    deliveryTime: '25–30 min',
    deliveryTimeMin: 25,
    deliveryFee: 35,
    distance: 1.5,
    priceRange: '₹₹',
    isVegetarian: false,
    hasOffer: true,
    offerText: '₹100 OFF on ₹400+',
    categories: ['Pizza'],
    popularDishes: ['Four Cheese', 'BBQ Chicken', 'Truffle Mushroom'],
  },
  {
    id: 'chai-waale',
    name: 'Chai Waale',
    description: 'Authentic Indian chai, street snacks, and freshly made sandwiches.',
    image: 'https://images.unsplash.com/photo-1556679343-c7306c1976bc?w=600&h=400&fit=crop&q=80',
    cuisine: 'Café • Snacks',
    rating: 4.2,
    reviewCount: 2100,
    deliveryTime: '10–15 min',
    deliveryTimeMin: 10,
    deliveryFee: 15,
    distance: 0.3,
    priceRange: '₹',
    isVegetarian: true,
    hasOffer: false,
    offerText: '',
    categories: ['Coffee'],
    popularDishes: ['Masala Chai', 'Vada Pav', 'Bombay Sandwich'],
  },
  {
    id: 'sushi-central',
    name: 'Sushi Central',
    description: 'Fresh sushi rolls, poke bowls, and Japanese bento boxes.',
    image: 'https://images.unsplash.com/photo-1553621042-f6e147245754?w=600&h=400&fit=crop&q=80',
    cuisine: 'Japanese • Sushi',
    rating: 4.6,
    reviewCount: 920,
    deliveryTime: '30–40 min',
    deliveryTimeMin: 30,
    deliveryFee: 45,
    distance: 2.4,
    priceRange: '₹₹₹',
    isVegetarian: false,
    hasOffer: false,
    offerText: '',
    categories: ['Sushi'],
    popularDishes: ['California Roll', 'Tuna Poke Bowl', 'Edamame'],
  },
]

export const categoryList = [
  'All',
  'North Indian and Mughlai',
  'Punjabi and Tandoori',
  'Biryani',
  'South Indian',
  'Pizza',
  'Italian and Pasta',
  'Burgers and American Fast Food',
  'Chinese',
  'Asian and Sushi',
  'Momos and Tibetan',
  'Rolls and Wraps',
  'Street Food and Chaat',
  'Dhaba and Thali',
  'Kebab and Grill',
  'Café and Sandwiches',
  'Bakery',
  'Desserts and Ice Cream',
  'Healthy Food and Beverages',
] as const

export type CategoryName = typeof categoryList[number]

export function normalizeCategory(cat: string | null | undefined): CategoryName {
  if (!cat) return 'All'
  const trimmed = cat.trim()
  if (categoryList.includes(trimmed as any)) {
    return trimmed as CategoryName
  }
  const lower = trimmed.toLowerCase()
  if (lower.includes('burger')) return 'Burgers and American Fast Food'
  if (lower.includes('pizza')) return 'Pizza'
  if (lower.includes('asian') || lower.includes('sushi')) return 'Asian and Sushi'
  if (lower.includes('mexican')) return 'Street Food and Chaat'
  if (lower.includes('healthy')) return 'Healthy Food and Beverages'
  if (lower.includes('dessert') || lower.includes('sweet')) return 'Desserts and Ice Cream'
  if (lower.includes('coffee') || lower.includes('caf')) return 'Café and Sandwiches'
  if (lower.includes('biryani')) return 'Biryani'
  if (lower.includes('punjabi') || lower.includes('tandoori')) return 'Punjabi and Tandoori'
  if (lower.includes('north indian') || lower.includes('mughlai')) return 'North Indian and Mughlai'
  if (lower.includes('south indian')) return 'South Indian'
  if (lower.includes('thali') || lower.includes('dhaba')) return 'Dhaba and Thali'
  if (lower.includes('chaat') || lower.includes('street')) return 'Street Food and Chaat'
  if (lower.includes('chinese')) return 'Chinese'
  if (lower.includes('momo')) return 'Momos and Tibetan'
  if (lower.includes('roll') || lower.includes('wrap')) return 'Rolls and Wraps'
  if (lower.includes('kebab') || lower.includes('grill')) return 'Kebab and Grill'
  if (lower.includes('bakery')) return 'Bakery'
  return 'All'
}

export type SortOption =
  | 'recommended'
  | 'rating'
  | 'fastest'
  | 'nearest'
  | 'price-low'
  | 'price-high'

export const sortOptions: { label: string; value: SortOption }[] = [
  { label: 'Recommended', value: 'recommended' },
  { label: 'Highest rated', value: 'rating' },
  { label: 'Fastest delivery', value: 'fastest' },
  { label: 'Nearest', value: 'nearest' },
  { label: 'Price: Low to High', value: 'price-low' },
  { label: 'Price: High to Low', value: 'price-high' },
]

export interface Filters {
  minRating: number | null
  maxDeliveryTime: number | null
  maxDistance: number | null
  priceRange: string[]
  vegetarianOnly: boolean
  offersOnly: boolean
}

export const defaultFilters: Filters = {
  minRating: null,
  maxDeliveryTime: null,
  maxDistance: null,
  priceRange: [],
  vegetarianOnly: false,
  offersOnly: false,
}
