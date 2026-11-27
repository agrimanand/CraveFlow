// Extended restaurant detail data with menus, customizations, and reviews

export interface Customization {
  id: string
  name: string
  type: 'radio' | 'checkbox'
  required: boolean
  options: { id: string; name: string; price: number }[]
}

export interface MenuItemData {
  id: string
  name: string
  description: string
  image: string
  price: number
  category: string
  isVegetarian: boolean
  isBestseller: boolean
  rating: number | null
  ingredients: string[]
  customizations: Customization[]
}

export interface ReviewData {
  id: string
  name: string
  avatar?: string
  rating: number
  review: string
  date: string
}

export interface RestaurantDetail {
  id: string
  name: string
  description: string
  image: string
  logo: string
  cuisine: string
  rating: number
  reviewCount: number
  deliveryTime: string
  deliveryFee: number
  distance: number
  priceRange: string
  isVegetarian: boolean
  isOpen: boolean
  hasOffer: boolean
  offerText: string
  offerCode: string
  address: string
  openingHours: string
  menuCategories: string[]
  menuItems: MenuItemData[]
  reviews: ReviewData[]
}

export const restaurantDetails: Record<string, RestaurantDetail> = {
  'the-burger-house': {
    id: 'the-burger-house',
    name: 'The Burger House',
    description: 'Juicy handcrafted burgers with premium toppings, fresh sides, and signature sauces. We source our beef locally and bake our buns in-house every morning for the perfect bite.',
    image: 'https://images.unsplash.com/photo-1571091718767-18b5b1457add?w=1200&h=500&fit=crop&q=80',
    logo: 'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=100&h=100&fit=crop&q=80',
    cuisine: 'American • Burgers • Fast Food',
    rating: 4.8,
    reviewCount: 2400,
    deliveryTime: '25–30 min',
    deliveryFee: 30,
    distance: 1.8,
    priceRange: '₹₹',
    isVegetarian: false,
    isOpen: true,
    hasOffer: true,
    offerText: '20% OFF up to ₹100',
    offerCode: 'CRAVE20',
    address: 'Shop 12, Main GT Road, Shahbad Markanda, Haryana 136135',
    openingHours: '11:00 AM – 11:00 PM (Mon–Sun)',
    menuCategories: ['Recommended', 'Burgers', 'Combos', 'Sides', 'Drinks', 'Desserts'],
    menuItems: [
      {
        id: 'classic-smash',
        name: 'Classic Smash Burger',
        description: 'Double beef patty, cheddar, caramelized onions and house sauce on a brioche bun.',
        image: 'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=500&h=500&fit=crop&q=80',
        price: 299,
        category: 'Burgers',
        isVegetarian: false,
        isBestseller: true,
        rating: 4.9,
        ingredients: ['Beef patty', 'Cheddar cheese', 'Caramelized onions', 'House sauce', 'Brioche bun', 'Lettuce', 'Tomato'],
        customizations: [
          {
            id: 'sauce',
            name: 'Choose your sauce',
            type: 'radio',
            required: true,
            options: [
              { id: 'house', name: 'House Sauce', price: 0 },
              { id: 'spicy-mayo', name: 'Spicy Mayo', price: 0 },
              { id: 'garlic-aioli', name: 'Garlic Aioli', price: 0 },
            ],
          },
          {
            id: 'extras',
            name: 'Extras',
            type: 'checkbox',
            required: false,
            options: [
              { id: 'extra-cheese', name: 'Extra Cheese', price: 40 },
              { id: 'extra-patty', name: 'Extra Patty', price: 90 },
              { id: 'bacon', name: 'Crispy Bacon', price: 60 },
              { id: 'jalapenos', name: 'Jalapeños', price: 20 },
            ],
          },
        ],
      },
      {
        id: 'bbq-bacon-stack',
        name: 'BBQ Bacon Stack',
        description: 'Smoky BBQ sauce, crispy bacon, pepper jack cheese and onion rings.',
        image: 'https://images.unsplash.com/photo-1553979459-d2229ba7433b?w=500&h=500&fit=crop&q=80',
        price: 349,
        category: 'Burgers',
        isVegetarian: false,
        isBestseller: true,
        rating: 4.8,
        ingredients: ['Beef patty', 'Pepper jack cheese', 'Bacon', 'Onion rings', 'BBQ sauce', 'Brioche bun'],
        customizations: [
          {
            id: 'extras',
            name: 'Extras',
            type: 'checkbox',
            required: false,
            options: [
              { id: 'extra-cheese', name: 'Extra Cheese', price: 40 },
              { id: 'extra-patty', name: 'Extra Patty', price: 90 },
            ],
          },
        ],
      },
      {
        id: 'mushroom-swiss',
        name: 'Mushroom Swiss Burger',
        description: 'Sautéed mushrooms, Swiss cheese, truffle mayo on a toasted sesame bun.',
        image: 'https://images.unsplash.com/photo-1572802419224-296b0aeee0d9?w=500&h=500&fit=crop&q=80',
        price: 329,
        category: 'Burgers',
        isVegetarian: false,
        isBestseller: false,
        rating: 4.6,
        ingredients: ['Beef patty', 'Swiss cheese', 'Mushrooms', 'Truffle mayo', 'Sesame bun'],
        customizations: [
          {
            id: 'extras',
            name: 'Extras',
            type: 'checkbox',
            required: false,
            options: [
              { id: 'extra-cheese', name: 'Extra Cheese', price: 40 },
              { id: 'extra-mushrooms', name: 'Extra Mushrooms', price: 30 },
            ],
          },
        ],
      },
      {
        id: 'veggie-supreme',
        name: 'Veggie Supreme Burger',
        description: 'Crispy paneer patty, fresh veggies, chipotle sauce and melted cheese.',
        image: 'https://images.unsplash.com/photo-1525059696034-4967a8e1dca2?w=500&h=500&fit=crop&q=80',
        price: 249,
        category: 'Burgers',
        isVegetarian: true,
        isBestseller: false,
        rating: 4.5,
        ingredients: ['Paneer patty', 'Cheddar cheese', 'Lettuce', 'Tomato', 'Chipotle sauce'],
        customizations: [
          {
            id: 'sauce',
            name: 'Choose your sauce',
            type: 'radio',
            required: true,
            options: [
              { id: 'chipotle', name: 'Chipotle', price: 0 },
              { id: 'mint-mayo', name: 'Mint Mayo', price: 0 },
              { id: 'tandoori', name: 'Tandoori Mayo', price: 0 },
            ],
          },
        ],
      },
      {
        id: 'burger-combo',
        name: 'Classic Combo',
        description: 'Classic Smash Burger + Regular Fries + Soft Drink. Best value!',
        image: 'https://images.unsplash.com/photo-1594212699903-ec8a3eca50f5?w=500&h=500&fit=crop&q=80',
        price: 449,
        category: 'Combos',
        isVegetarian: false,
        isBestseller: true,
        rating: 4.7,
        ingredients: ['Smash Burger', 'French Fries', 'Coca-Cola 300ml'],
        customizations: [
          {
            id: 'drink',
            name: 'Choose your drink',
            type: 'radio',
            required: true,
            options: [
              { id: 'coke', name: 'Coca-Cola', price: 0 },
              { id: 'pepsi', name: 'Pepsi', price: 0 },
              { id: 'sprite', name: 'Sprite', price: 0 },
              { id: 'shake', name: 'Milkshake (Upgrade)', price: 60 },
            ],
          },
        ],
      },
      {
        id: 'double-combo',
        name: 'Double Trouble Combo',
        description: 'BBQ Bacon Stack + Loaded Fries + Milkshake. For the hungry ones.',
        image: 'https://images.unsplash.com/photo-1610440042657-612c34d95e9f?w=500&h=500&fit=crop&q=80',
        price: 649,
        category: 'Combos',
        isVegetarian: false,
        isBestseller: false,
        rating: 4.6,
        ingredients: ['BBQ Bacon Stack', 'Loaded Fries', 'Chocolate Milkshake'],
        customizations: [],
      },
      {
        id: 'truffle-fries',
        name: 'Truffle Fries',
        description: 'Crispy golden fries tossed in truffle oil, parmesan, and fresh herbs.',
        image: 'https://images.unsplash.com/photo-1630384060421-cb20d0e0649d?w=500&h=500&fit=crop&q=80',
        price: 179,
        category: 'Sides',
        isVegetarian: true,
        isBestseller: true,
        rating: 4.8,
        ingredients: ['Potatoes', 'Truffle oil', 'Parmesan', 'Fresh herbs', 'Sea salt'],
        customizations: [],
      },
      {
        id: 'loaded-fries',
        name: 'Loaded Cheese Fries',
        description: 'Crispy fries topped with melted cheese, jalapeños, and sour cream.',
        image: 'https://images.unsplash.com/photo-1585109649139-366815a0d713?w=500&h=500&fit=crop&q=80',
        price: 199,
        category: 'Sides',
        isVegetarian: true,
        isBestseller: false,
        rating: 4.5,
        ingredients: ['Potatoes', 'Cheese sauce', 'Jalapeños', 'Sour cream'],
        customizations: [],
      },
      {
        id: 'onion-rings',
        name: 'Onion Rings',
        description: 'Beer-battered crispy onion rings with ranch dipping sauce.',
        image: 'https://images.unsplash.com/photo-1639024471283-03518883512d?w=500&h=500&fit=crop&q=80',
        price: 149,
        category: 'Sides',
        isVegetarian: true,
        isBestseller: false,
        rating: 4.3,
        ingredients: ['Onions', 'Beer batter', 'Ranch sauce'],
        customizations: [],
      },
      {
        id: 'coke',
        name: 'Coca-Cola',
        description: 'Chilled 300ml bottle.',
        image: 'https://images.unsplash.com/photo-1629203851122-3726ecdf080e?w=500&h=500&fit=crop&q=80',
        price: 60,
        category: 'Drinks',
        isVegetarian: true,
        isBestseller: false,
        rating: null,
        ingredients: [],
        customizations: [],
      },
      {
        id: 'chocolate-shake',
        name: 'Chocolate Milkshake',
        description: 'Thick and creamy chocolate milkshake made with real Belgian chocolate.',
        image: 'https://images.unsplash.com/photo-1572490122747-3968b75cc699?w=500&h=500&fit=crop&q=80',
        price: 179,
        category: 'Drinks',
        isVegetarian: true,
        isBestseller: false,
        rating: 4.6,
        ingredients: ['Milk', 'Belgian chocolate', 'Vanilla ice cream', 'Whipped cream'],
        customizations: [],
      },
      {
        id: 'oreo-shake',
        name: 'Oreo Milkshake',
        description: 'Cookies and cream milkshake topped with crushed Oreos.',
        image: 'https://images.unsplash.com/photo-1577805947697-89e18249d767?w=500&h=500&fit=crop&q=80',
        price: 199,
        category: 'Drinks',
        isVegetarian: true,
        isBestseller: false,
        rating: 4.5,
        ingredients: ['Milk', 'Oreo cookies', 'Vanilla ice cream'],
        customizations: [],
      },
      {
        id: 'brownie-sundae',
        name: 'Brownie Sundae',
        description: 'Warm chocolate brownie with vanilla ice cream, hot fudge and nuts.',
        image: 'https://images.unsplash.com/photo-1606313564200-e75d5e30476c?w=500&h=500&fit=crop&q=80',
        price: 229,
        category: 'Desserts',
        isVegetarian: true,
        isBestseller: true,
        rating: 4.9,
        ingredients: ['Chocolate brownie', 'Vanilla ice cream', 'Hot fudge', 'Almonds'],
        customizations: [],
      },
      {
        id: 'cheesecake',
        name: 'New York Cheesecake',
        description: 'Classic creamy cheesecake with a graham cracker crust and berry compote.',
        image: 'https://images.unsplash.com/photo-1565958011703-44f9829ba187?w=500&h=500&fit=crop&q=80',
        price: 249,
        category: 'Desserts',
        isVegetarian: true,
        isBestseller: false,
        rating: 4.7,
        ingredients: ['Cream cheese', 'Graham cracker', 'Berry compote', 'Whipped cream'],
        customizations: [],
      },
    ],
    reviews: [
      {
        id: 'r1',
        name: 'Rahul Verma',
        rating: 5,
        review: 'Best burgers in town! The Classic Smash is absolutely incredible. Perfectly cooked patty and the house sauce is addictive.',
        date: '2 days ago',
      },
      {
        id: 'r2',
        name: 'Sneha Iyer',
        rating: 4,
        review: 'Great food quality and fast delivery. The truffle fries are amazing. Only wish they had more vegetarian burger options.',
        date: '1 week ago',
      },
      {
        id: 'r3',
        name: 'Arjun Mehta',
        rating: 5,
        review: 'Ordered the Double Trouble Combo and it was massive. Excellent value for money. Will definitely order again!',
        date: '2 weeks ago',
      },
    ],
  },
  'pizza-napoli': {
    id: 'pizza-napoli',
    name: 'Pizza Napoli',
    description: 'Wood-fired Neapolitan pizzas with hand-stretched dough, San Marzano tomatoes, and imported Italian cheese. Our dough ferments for 72 hours for the perfect crust.',
    image: 'https://images.unsplash.com/photo-1574071318508-1cdbab80d002?w=1200&h=500&fit=crop&q=80',
    logo: 'https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=100&h=100&fit=crop&q=80',
    cuisine: 'Italian • Pizza • Pasta',
    rating: 4.7,
    reviewCount: 3200,
    deliveryTime: '20–25 min',
    deliveryFee: 25,
    distance: 0.8,
    priceRange: '₹₹',
    isVegetarian: false,
    isOpen: true,
    hasOffer: true,
    offerText: 'Buy 1 Get 1 Free',
    offerCode: 'BOGO',
    address: 'Shop 4, Model Town Market, Shahbad Markanda, Haryana 136135',
    openingHours: '12:00 PM – 11:30 PM (Mon–Sun)',
    menuCategories: ['Recommended', 'Pizza', 'Pasta', 'Sides', 'Drinks', 'Desserts'],
    menuItems: [
      {
        id: 'margherita',
        name: 'Margherita',
        description: 'San Marzano tomatoes, fresh mozzarella, basil, and extra virgin olive oil.',
        image: 'https://images.unsplash.com/photo-1574071318508-1cdbab80d002?w=500&h=500&fit=crop&q=80',
        price: 349,
        category: 'Pizza',
        isVegetarian: true,
        isBestseller: true,
        rating: 4.9,
        ingredients: ['San Marzano tomatoes', 'Fresh mozzarella', 'Basil', 'Olive oil', '72-hour dough'],
        customizations: [
          {
            id: 'size',
            name: 'Choose size',
            type: 'radio',
            required: true,
            options: [
              { id: 'regular', name: 'Regular (8")', price: 0 },
              { id: 'large', name: 'Large (12")', price: 120 },
            ],
          },
          {
            id: 'toppings',
            name: 'Extra toppings',
            type: 'checkbox',
            required: false,
            options: [
              { id: 'olives', name: 'Olives', price: 40 },
              { id: 'mushrooms', name: 'Mushrooms', price: 50 },
              { id: 'jalapenos', name: 'Jalapeños', price: 30 },
            ],
          },
        ],
      },
      {
        id: 'pepperoni-supreme',
        name: 'Pepperoni Supreme',
        description: 'Loaded with spicy pepperoni, mozzarella, and our signature tomato sauce.',
        image: 'https://images.unsplash.com/photo-1628840042765-356cda07504e?w=500&h=500&fit=crop&q=80',
        price: 449,
        category: 'Pizza',
        isVegetarian: false,
        isBestseller: true,
        rating: 4.8,
        ingredients: ['Pepperoni', 'Mozzarella', 'Tomato sauce', 'Oregano'],
        customizations: [
          {
            id: 'size',
            name: 'Choose size',
            type: 'radio',
            required: true,
            options: [
              { id: 'regular', name: 'Regular (8")', price: 0 },
              { id: 'large', name: 'Large (12")', price: 120 },
            ],
          },
        ],
      },
      {
        id: 'garlic-bread',
        name: 'Garlic Bread',
        description: 'Freshly baked bread with garlic butter, herbs, and melted cheese.',
        image: 'https://images.unsplash.com/photo-1619535860434-ba1d8fa12536?w=500&h=500&fit=crop&q=80',
        price: 149,
        category: 'Sides',
        isVegetarian: true,
        isBestseller: true,
        rating: 4.6,
        ingredients: ['Bread', 'Garlic butter', 'Herbs', 'Mozzarella'],
        customizations: [],
      },
      {
        id: 'penne-arrabbiata',
        name: 'Penne Arrabbiata',
        description: 'Penne pasta in spicy tomato sauce with garlic, chili, and parsley.',
        image: 'https://images.unsplash.com/photo-1621996346565-e3dbc646d9a9?w=500&h=500&fit=crop&q=80',
        price: 279,
        category: 'Pasta',
        isVegetarian: true,
        isBestseller: false,
        rating: 4.4,
        ingredients: ['Penne', 'Tomato sauce', 'Garlic', 'Red chili', 'Parsley', 'Parmesan'],
        customizations: [],
      },
      {
        id: 'tiramisu',
        name: 'Tiramisu',
        description: 'Classic Italian dessert with espresso-soaked ladyfingers and mascarpone cream.',
        image: 'https://images.unsplash.com/photo-1571877227200-a0d98ea607e9?w=500&h=500&fit=crop&q=80',
        price: 229,
        category: 'Desserts',
        isVegetarian: true,
        isBestseller: false,
        rating: 4.7,
        ingredients: ['Ladyfingers', 'Espresso', 'Mascarpone', 'Cocoa powder'],
        customizations: [],
      },
      {
        id: 'lemonade-np',
        name: 'Fresh Lemonade',
        description: 'Freshly squeezed lemonade with mint and a hint of ginger.',
        image: 'https://images.unsplash.com/photo-1621263764928-df1444c5e859?w=500&h=500&fit=crop&q=80',
        price: 99,
        category: 'Drinks',
        isVegetarian: true,
        isBestseller: false,
        rating: null,
        ingredients: ['Lemon', 'Mint', 'Ginger', 'Sugar'],
        customizations: [],
      },
    ],
    reviews: [
      {
        id: 'r1',
        name: 'Priya Nair',
        rating: 5,
        review: 'The Margherita is the best I have had outside of Italy. The 72-hour dough makes all the difference!',
        date: '3 days ago',
      },
      {
        id: 'r2',
        name: 'Vikram Rao',
        rating: 5,
        review: 'Consistently excellent pizzas. Fast delivery and the pizza arrives piping hot. Love the pepperoni!',
        date: '5 days ago',
      },
      {
        id: 'r3',
        name: 'Ananya Gupta',
        rating: 4,
        review: 'Great flavors and authentic taste. The garlic bread is a must-try. Slightly pricey but worth it.',
        date: '1 week ago',
      },
    ],
  },
}

/**
 * Get restaurant detail by ID.
 * Falls back to a default restaurant (The Burger House) if not found.
 */
export function getRestaurantDetail(id: string): RestaurantDetail {
  return restaurantDetails[id] || restaurantDetails['the-burger-house']
}
