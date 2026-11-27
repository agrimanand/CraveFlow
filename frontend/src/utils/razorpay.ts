export function loadRazorpayScript(): Promise<boolean> {
  return new Promise((resolve) => {
    if (typeof window === 'undefined') {
      return resolve(false)
    }
    if ((window as any).Razorpay) {
      return resolve(true)
    }
    const script = document.createElement('script')
    script.src = 'https://checkout.razorpay.com/v1/checkout.js'
    script.async = true
    script.onload = () => resolve(true)
    script.onerror = () => resolve(false)
    document.body.appendChild(script)
  })
}

export interface RazorpayCheckoutOptions {
  keyId: string
  amountInPaise: number
  currency: string
  razorpayOrderId: string
  name?: string
  description?: string
  prefill?: {
    name?: string
    email?: string
    contact?: string
  }
  onSuccess: (response: {
    razorpay_payment_id: string
    razorpay_order_id: string
    razorpay_signature: string
  }) => void
  onDismiss?: () => void
}

export async function openRazorpayCheckout(options: RazorpayCheckoutOptions): Promise<void> {
  const loaded = await loadRazorpayScript()
  if (!loaded) {
    throw new Error('Razorpay SDK failed to load. Please check your internet connection.')
  }

  const razorpay = new (window as any).Razorpay({
    key: options.keyId,
    amount: options.amountInPaise,
    currency: options.currency || 'INR',
    name: options.name || 'CraveFlow',
    description: options.description || 'Food Delivery Order',
    order_id: options.razorpayOrderId,
    handler: options.onSuccess,
    prefill: options.prefill || {},
    theme: {
      color: '#f97316',
      backdrop_color: 'rgba(0,0,0,0.6)',
    },
    config: {
      display: {
        blocks: {
          upi_qr: {
            name: 'Scan UPI QR Code',
            instruments: [
              {
                method: 'upi',
                flows: ['qr'],
              },
            ],
          },
          upi_apps: {
            name: 'Pay with UPI Apps / ID',
            instruments: [
              {
                method: 'upi',
                flows: ['intent', 'collect'],
              },
            ],
          },
        },
        sequence: ['block.upi_qr', 'block.upi_apps'],
        preferences: {
          show_default_blocks: true,
        },
      },
    },
    method: {
      upi: true,
      card: false,
      netbanking: false,
      wallet: false,
      paylater: false,
      emi: false,
    },
    modal: {
      ondismiss: () => {
        if (options.onDismiss) {
          options.onDismiss()
        }
      },
    },
  })

  razorpay.open()
}
