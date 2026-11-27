import { formatMoney } from '@/utils/pricing';
import { useEffect, useState } from 'react'
import { User, LogOut, MapPin, Plus, Trash2, CheckCircle, Heart, Star, Clock, Pencil } from 'lucide-react'
import { PageTransition, EmptyState } from '@/components/common'
import { Button, useToast } from '@/components/ui'
import { useAuth } from '@/context/AuthContext'
import { useNavigate, useLocation } from 'react-router-dom'
import { addressApi } from '@/api/addresses'
import { favoriteApi } from '@/api/favorites'
import type { AddressResponseDto, FavoriteResponseDto } from '@/types'
import { cn } from '@/utils'

export function Profile() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const { toast } = useToast()

  const [activeTab, setActiveTab] = useState<'profile' | 'addresses' | 'favorites'>(
    location.state?.tab === 'addresses' ? 'addresses' : (location.state?.tab === 'favorites' ? 'favorites' : 'profile')
  )
  const [addresses, setAddresses] = useState<AddressResponseDto[]>([])
  const [favorites, setFavorites] = useState<FavoriteResponseDto[]>([])
  const [isLoading, setIsLoading] = useState(false)
  
  // Add/Edit Address Form State
  const [showAddForm, setShowAddForm] = useState(false)
  const [editingId, setEditingId] = useState<string | null>(null)
  const [deletingId, setDeletingId] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [formData, setFormData] = useState({
    label: 'Home',
    addressLine1: '',
    addressLine2: '',
    city: 'Shahbad Markanda',
    state: 'Haryana',
    postalCode: '136135',
  })

  useEffect(() => {
    if (user && activeTab === 'addresses') {
      fetchAddresses()
    } else if (user && activeTab === 'favorites') {
      fetchFavorites()
    }
  }, [user, activeTab])

  const fetchAddresses = async () => {
    try {
      setIsLoading(true)
      const data = await addressApi.getUserAddresses()
      setAddresses(data)
    } catch (error) {
      console.error('Failed to fetch addresses', error)
      toast('error', 'Failed to load addresses')
    } finally {
      setIsLoading(false)
    }
  }

  const fetchFavorites = async () => {
    try {
      setIsLoading(true)
      const data = await favoriteApi.getUserFavorites()
      setFavorites(data)
    } catch (error) {
      console.error('Failed to fetch favorites', error)
      toast('error', 'Failed to load favorites')
    } finally {
      setIsLoading(false)
    }
  }

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  const handleStartAdd = () => {
    setEditingId(null)
    setFormData({
      label: 'Home',
      addressLine1: '',
      addressLine2: '',
      city: 'Shahbad Markanda',
      state: 'Haryana',
      postalCode: '136135',
    })
    setShowAddForm(true)
  }

  const handleStartEdit = (addr: AddressResponseDto) => {
    setEditingId(addr.id)
    setFormData({
      label: addr.label || 'Home',
      addressLine1: addr.addressLine1 || '',
      addressLine2: addr.addressLine2 || '',
      city: addr.city || 'Shahbad Markanda',
      state: addr.state || 'Haryana',
      postalCode: addr.postalCode || '136135',
    })
    setShowAddForm(true)
  }

  const handleSaveAddress = async (e: React.FormEvent) => {
    e.preventDefault()
    if (formData.postalCode.trim() !== '136135') {
      toast('error', 'CraveFlow currently operates exclusively in Shahbad Markanda (PIN 136135).')
      return
    }
    setIsSubmitting(true)
    try {
      if (editingId) {
        await addressApi.updateAddress(editingId, formData)
        toast('success', 'Address updated successfully')
      } else {
        await addressApi.addAddress({
          ...formData,
          isDefault: addresses.length === 0, // First address is default
        })
        toast('success', 'Address added successfully')
      }
      setShowAddForm(false)
      setEditingId(null)
      setFormData({ label: 'Home', addressLine1: '', addressLine2: '', city: 'Shahbad Markanda', state: 'Haryana', postalCode: '136135' })
      fetchAddresses()
    } catch (error: any) {
      console.error('Failed to save address', error)
      const msg = error.response?.data?.message || (editingId ? 'Failed to update address' : 'Failed to add address')
      toast('error', msg)
    } finally {
      setIsSubmitting(false)
    }
  }

  const handleDeleteAddress = async (id: string) => {
    if (deletingId) return
    if (addresses.length <= 1) {
      toast('error', 'Cannot delete your only saved address. Please add another address first.')
      return
    }
    setDeletingId(id)
    try {
      await addressApi.deleteAddress(id)
      toast('success', 'Address deleted successfully')
      await fetchAddresses()
    } catch (error: any) {
      console.error('Failed to delete address', error)
      const msg = error.response?.data?.message || 'Failed to delete address'
      toast('error', msg)
    } finally {
      setDeletingId(null)
    }
  }

  const handleSetDefault = async (id: string) => {
    try {
      await addressApi.setDefaultAddress(id)
      toast('success', 'Default address updated')
      fetchAddresses()
    } catch (error) {
      console.error('Failed to set default address', error)
      toast('error', 'Failed to set default address')
    }
  }

  return (
    <PageTransition>
      <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-8">
          <h1 className="text-2xl font-bold text-[var(--text-primary)]">
            My Account
          </h1>
          {user && (
            <Button variant="ghost" onClick={handleLogout} className="text-error-500 hover:text-error-600 hover:bg-error-50 dark:hover:bg-error-500/10">
              <LogOut size={16} className="mr-2" />
              Sign Out
            </Button>
          )}
        </div>

        {!user ? (
          <EmptyState
            icon={<User size={28} />}
            title="Sign in to view profile"
            description="Your profile details, saved addresses, and preferences will appear here."
            action={
              <Button onClick={() => navigate('/login')}>
                Sign In
              </Button>
            }
          />
        ) : (
          <div className="flex flex-col md:flex-row gap-8">
            {/* Sidebar Tabs */}
            <div className="w-full md:w-64 flex flex-row md:flex-col gap-2 overflow-x-auto pb-2 md:pb-0 hide-scrollbar">
              <button
                onClick={() => setActiveTab('profile')}
                className={cn(
                  'flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-medium transition-colors flex-shrink-0',
                  activeTab === 'profile'
                    ? 'bg-primary-50 text-primary-600 dark:bg-primary-950/30 dark:text-primary-400'
                    : 'text-[var(--text-secondary)] hover:bg-[var(--surface-elevated)]'
                )}
              >
                <User size={18} />
                Profile Details
              </button>
              <button
                onClick={() => setActiveTab('addresses')}
                className={cn(
                  'flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-medium transition-colors flex-shrink-0',
                  activeTab === 'addresses'
                    ? 'bg-primary-50 text-primary-600 dark:bg-primary-950/30 dark:text-primary-400'
                    : 'text-[var(--text-secondary)] hover:bg-[var(--surface-elevated)]'
                )}
              >
                <MapPin size={18} />
                Saved Addresses
              </button>
              <button
                onClick={() => setActiveTab('favorites')}
                className={cn(
                  'flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-medium transition-colors flex-shrink-0',
                  activeTab === 'favorites'
                    ? 'bg-primary-50 text-primary-600 dark:bg-primary-950/30 dark:text-primary-400'
                    : 'text-[var(--text-secondary)] hover:bg-[var(--surface-elevated)]'
                )}
              >
                <Heart size={18} />
                Favorites
              </button>
            </div>

            {/* Content Area */}
            <div className="flex-1 min-w-0">
              {activeTab === 'profile' && (
                <div className="bg-[var(--surface-elevated)] p-6 rounded-2xl border border-[var(--border-primary)] shadow-sm">
                  <div className="flex items-center gap-5 mb-8 pb-8 border-b border-[var(--border-secondary)]">
                    <div className="w-20 h-20 bg-primary-100 dark:bg-primary-900/30 text-primary-600 dark:text-primary-400 rounded-2xl flex items-center justify-center text-3xl font-bold">
                      {user.name.charAt(0).toUpperCase()}
                    </div>
                    <div>
                      <h2 className="text-xl font-bold text-[var(--text-primary)]">{user.name}</h2>
                      <p className="text-[var(--text-secondary)] mt-1">{user.email}</p>
                      <span className="inline-block px-2.5 py-1 bg-primary-50 dark:bg-primary-900/30 text-primary-600 dark:text-primary-400 text-xs rounded-lg mt-3 font-semibold tracking-wide">
                        {user.role}
                      </span>
                    </div>
                  </div>
                  
                  <div className="space-y-4">
                    <h3 className="text-lg font-semibold text-[var(--text-primary)]">Personal Information</h3>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-6">
                      <div className="p-4 rounded-xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)]">
                        <label className="block text-xs font-medium text-[var(--text-tertiary)] uppercase tracking-wider mb-1">Full Name</label>
                        <p className="text-sm font-medium text-[var(--text-primary)]">{user.name}</p>
                      </div>
                      <div className="p-4 rounded-xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)]">
                        <label className="block text-xs font-medium text-[var(--text-tertiary)] uppercase tracking-wider mb-1">Email Address</label>
                        <p className="text-sm font-medium text-[var(--text-primary)]">{user.email}</p>
                      </div>
                    </div>
                  </div>
                </div>
              )}

              {activeTab === 'addresses' && (
                <div className="space-y-6">
                  {showAddForm ? (
                    <div className="bg-[var(--surface-elevated)] p-6 rounded-2xl border border-[var(--border-primary)] shadow-sm">
                      <h2 className="text-lg font-bold text-[var(--text-primary)] mb-4">
                        {editingId ? 'Edit Address' : 'Add New Address'}
                      </h2>
                      <form onSubmit={handleSaveAddress} className="space-y-4">
                        <div>
                          <label className="block text-sm font-medium text-[var(--text-primary)] mb-1">Label (e.g., Home, Work)</label>
                          <input 
                            required
                            type="text"
                            value={formData.label}
                            onChange={(e) => setFormData({...formData, label: e.target.value})}
                            className="w-full px-4 py-2 bg-[var(--surface-primary)] border border-[var(--border-primary)] rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 mb-4"
                            placeholder="Home"
                          />
                          <label className="block text-sm font-medium text-[var(--text-primary)] mb-1">Street Address / House No.</label>
                          <input 
                            required
                            type="text"
                            value={formData.addressLine1}
                            onChange={(e) => setFormData({...formData, addressLine1: e.target.value})}
                            className="w-full px-4 py-2 bg-[var(--surface-primary)] border border-[var(--border-primary)] rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 mb-4"
                            placeholder="House No. 125, Model Town, Near Gurudwara"
                          />
                          <label className="block text-sm font-medium text-[var(--text-primary)] mb-1">Landmark / Colony (Optional)</label>
                          <input 
                            type="text"
                            value={formData.addressLine2}
                            onChange={(e) => setFormData({...formData, addressLine2: e.target.value})}
                            className="w-full px-4 py-2 bg-[var(--surface-primary)] border border-[var(--border-primary)] rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500"
                            placeholder="Near Community Centre"
                          />
                        </div>
                        <div className="grid grid-cols-2 gap-4">
                          <div>
                            <label className="block text-sm font-medium text-[var(--text-primary)] mb-1">City</label>
                            <input 
                              required
                              type="text"
                              value={formData.city}
                              onChange={(e) => setFormData({...formData, city: e.target.value})}
                              className="w-full px-4 py-2 bg-[var(--surface-primary)] border border-[var(--border-primary)] rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500"
                              placeholder="Shahbad Markanda"
                            />
                          </div>
                          <div>
                            <label className="block text-sm font-medium text-[var(--text-primary)] mb-1">State</label>
                            <input 
                              required
                              type="text"
                              value={formData.state}
                              onChange={(e) => setFormData({...formData, state: e.target.value})}
                              className="w-full px-4 py-2 bg-[var(--surface-primary)] border border-[var(--border-primary)] rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500"
                              placeholder="Haryana"
                            />
                          </div>
                        </div>
                        <div className="grid grid-cols-2 gap-4">
                          <div>
                            <label className="block text-sm font-medium text-[var(--text-primary)] mb-1">PIN Code</label>
                            <input 
                              required
                              type="text"
                              value={formData.postalCode}
                              onChange={(e) => setFormData({...formData, postalCode: e.target.value})}
                              className="w-full px-4 py-2 bg-[var(--surface-primary)] border border-[var(--border-primary)] rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500"
                              placeholder="136135"
                            />
                          </div>
                        </div>
                        <div className="flex items-center gap-3 pt-4">
                          <Button type="button" variant="outline" onClick={() => { setShowAddForm(false); setEditingId(null); }}>
                            Cancel
                          </Button>
                          <Button type="submit" disabled={isSubmitting}>
                            {isSubmitting ? 'Saving...' : (editingId ? 'Update Address' : 'Save Address')}
                          </Button>
                        </div>
                      </form>
                    </div>
                  ) : (
                    <>
                      <div className="flex items-center justify-between mb-4">
                        <h2 className="text-lg font-bold text-[var(--text-primary)]">Your Saved Addresses</h2>
                        <Button size="sm" onClick={handleStartAdd} leftIcon={<Plus size={16} />}>
                          Add New
                        </Button>
                      </div>

                      {isLoading ? (
                        <div className="space-y-4">
                          {[1,2].map(i => <div key={i} className="h-32 bg-[var(--surface-elevated)] rounded-xl animate-pulse" />)}
                        </div>
                      ) : addresses.length === 0 ? (
                        <div className="text-center py-12 bg-[var(--surface-elevated)] rounded-2xl border border-[var(--border-primary)] border-dashed">
                          <MapPin size={32} className="mx-auto text-[var(--text-tertiary)] mb-3" />
                          <p className="text-[var(--text-primary)] font-medium mb-1">No addresses found</p>
                          <p className="text-[var(--text-tertiary)] text-sm mb-4">Add your delivery addresses for a quicker checkout experience.</p>
                          <Button variant="outline" onClick={handleStartAdd}>Add Address</Button>
                        </div>
                      ) : (
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                          {addresses.map((addr) => (
                            <div key={addr.id} className={cn(
                              "relative p-5 rounded-2xl border transition-all",
                              addr.isDefault 
                                ? "border-primary-500 bg-primary-50 dark:bg-primary-950/20" 
                                : "border-[var(--border-primary)] bg-[var(--surface-elevated)]"
                            )}>
                              {addr.isDefault && (
                                <span className="absolute top-4 right-4 bg-primary-100 text-primary-700 dark:bg-primary-900/50 dark:text-primary-300 text-xs font-bold px-2 py-1 rounded">
                                  DEFAULT
                                </span>
                              )}
                              
                              <div className="flex items-start gap-3 mb-3">
                                <div className={cn(
                                  "w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0",
                                  addr.isDefault ? "bg-primary-100 text-primary-600 dark:bg-primary-900/50" : "bg-[var(--surface-secondary)] text-[var(--text-secondary)]"
                                )}>
                                  <MapPin size={20} />
                                </div>
                                <div className="pr-12">
                                  <p className="text-sm font-semibold text-[var(--text-primary)] mb-1">{addr.label}</p>
                                  <p className="text-sm text-[var(--text-secondary)]">{addr.addressLine1}</p>
                                  {addr.addressLine2 && <p className="text-sm text-[var(--text-muted)]">{addr.addressLine2}</p>}
                                  <p className="text-sm text-[var(--text-tertiary)]">{addr.city}, {addr.state} {addr.postalCode}</p>
                                </div>
                              </div>
                              
                              <div className="flex items-center gap-2 mt-4 pt-4 border-t border-[var(--border-secondary)]">
                                {!addr.isDefault && (
                                  <button 
                                    onClick={() => handleSetDefault(addr.id)}
                                    className="flex items-center gap-1.5 text-xs font-medium text-[var(--text-secondary)] hover:text-primary-500 transition-colors"
                                  >
                                    <CheckCircle size={14} /> Set as default
                                  </button>
                                )}
                                <div className="flex-1" />
                                <button
                                  type="button"
                                  onClick={() => handleStartEdit(addr)}
                                  className="p-1.5 text-[var(--text-tertiary)] hover:text-primary-500 transition-colors rounded-lg hover:bg-primary-50 dark:hover:bg-primary-500/10"
                                  title="Edit address"
                                >
                                  <Pencil size={16} />
                                </button>
                                <button 
                                  type="button"
                                  disabled={deletingId === addr.id}
                                  onClick={() => handleDeleteAddress(addr.id)}
                                  className={cn(
                                    "p-1.5 text-[var(--text-tertiary)] hover:text-error-500 transition-colors rounded-lg hover:bg-error-50 dark:hover:bg-error-500/10",
                                    deletingId === addr.id && "opacity-40 cursor-not-allowed"
                                  )}
                                  title="Delete address"
                                >
                                  <Trash2 size={16} />
                                </button>
                              </div>
                            </div>
                          ))}
                        </div>
                      )}
                    </>
                  )}
                </div>
              )}

              {activeTab === 'favorites' && (
                <div className="bg-[var(--surface-elevated)] p-6 rounded-2xl border border-[var(--border-primary)] shadow-sm">
                  <h2 className="text-xl font-bold text-[var(--text-primary)] mb-6">Favorite Restaurants</h2>
                  
                  {isLoading ? (
                    <div className="text-center py-10 text-[var(--text-muted)]">Loading favorites...</div>
                  ) : favorites.length === 0 ? (
                    <EmptyState
                      icon={<Heart size={24} />}
                      title="No favorites yet"
                      description="Restaurants you favorite will appear here."
                      action={
                        <Button onClick={() => navigate('/restaurants')}>
                          Browse Restaurants
                        </Button>
                      }
                    />
                  ) : (
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                      {favorites.map((fav) => (
                        <div key={fav.id} className="relative group rounded-xl border border-[var(--border-primary)] bg-[var(--surface-primary)] overflow-hidden shadow-sm hover:shadow-md transition-all cursor-pointer" onClick={() => navigate(`/restaurant/${fav.restaurantId}`)}>
                          <div className="h-32 overflow-hidden">
                            <img src={fav.restaurantLogo} alt={fav.restaurantName} className="w-full h-full object-cover transition-transform duration-500 group-hover:scale-105" />
                          </div>
                          <div className="p-4">
                            <h3 className="font-semibold text-[var(--text-primary)] truncate">{fav.restaurantName}</h3>
                            <p className="text-xs text-[var(--text-tertiary)] truncate mt-0.5">{fav.categories?.join(', ')}</p>
                            <div className="flex items-center gap-4 mt-3">
                              <span className="flex items-center gap-1 text-xs font-medium text-success-600">
                                <Star size={12} className="fill-success-600" /> {fav.restaurantRating}
                              </span>
                              <span className="text-xs text-[var(--text-muted)] flex items-center gap-1">
                                <Clock size={12} /> ₹{formatMoney(fav.deliveryFee)} delivery
                              </span>
                            </div>
                          </div>
                          <button
                            onClick={async (e) => {
                              e.stopPropagation();
                              try {
                                await favoriteApi.removeFavorite(fav.restaurantId);
                                fetchFavorites();
                                toast('success', 'Removed from favorites');
                              } catch(err) {
                                toast('error', 'Failed to remove favorite');
                              }
                            }}
                            className="absolute top-2 right-2 p-2 rounded-full bg-white/90 text-primary-500 hover:bg-white shadow-sm transition-colors"
                          >
                            <Heart size={14} className="fill-current" />
                          </button>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              )}
            </div>
          </div>
        )}
      </div>
    </PageTransition>
  )
}
