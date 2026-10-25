import { useState, useEffect } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { X, ScanLine, Loader2, CheckCircle } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { Button } from '@/components/ui'

interface QRScannerMockProps {
  isOpen: boolean
  onClose: () => void
}

export function QRScannerMock({ isOpen, onClose }: QRScannerMockProps) {
  const [scanningState, setScanningState] = useState<'idle' | 'scanning' | 'success'>('idle')
  const navigate = useNavigate()

  useEffect(() => {
    if (isOpen) {
      setScanningState('idle')
    }
  }, [isOpen])

  const handleScan = () => {
    setScanningState('scanning')
    
    // Simulate a scan delay
    setTimeout(() => {
      setScanningState('success')
      
      // Navigate to a restaurant page after success
      setTimeout(() => {
        onClose()
        // Assuming there's a restaurant with ID 1 in the mock DB, or we can just go to restaurants list
        navigate('/restaurants')
      }, 1500)
    }, 2000)
  }

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fixed inset-0 z-[200] flex items-center justify-center p-4">
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="absolute inset-0 bg-black/60 backdrop-blur-sm"
            onClick={onClose}
          />
          <motion.div
            initial={{ opacity: 0, scale: 0.95 }}
            animate={{ opacity: 1, scale: 1 }}
            exit={{ opacity: 0, scale: 0.95 }}
            className="relative w-full max-w-sm bg-[var(--surface-primary)] rounded-2xl shadow-xl overflow-hidden"
          >
            <div className="p-4 border-b border-[var(--border-primary)] flex items-center justify-between">
              <h3 className="text-lg font-semibold text-[var(--text-primary)] flex items-center gap-2">
                <ScanLine size={20} className="text-primary-500" />
                Scan QR Code
              </h3>
              <button
                onClick={onClose}
                className="p-1 text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--surface-secondary)] rounded-lg transition-colors"
              >
                <X size={20} />
              </button>
            </div>

            <div className="p-6">
              <div className="relative aspect-square w-full bg-black rounded-xl overflow-hidden flex items-center justify-center mb-6">
                {/* Mock Camera View */}
                <div className="absolute inset-0 opacity-40 mix-blend-overlay pointer-events-none" style={{ backgroundImage: 'radial-gradient(circle at center, transparent 30%, black 70%)' }}></div>
                
                {scanningState === 'idle' && (
                  <div className="absolute inset-8 border-2 border-dashed border-white/50 rounded-lg">
                    <div className="absolute top-0 left-0 w-8 h-8 border-t-4 border-l-4 border-primary-500 -mt-1 -ml-1 rounded-tl-lg" />
                    <div className="absolute top-0 right-0 w-8 h-8 border-t-4 border-r-4 border-primary-500 -mt-1 -mr-1 rounded-tr-lg" />
                    <div className="absolute bottom-0 left-0 w-8 h-8 border-b-4 border-l-4 border-primary-500 -mb-1 -ml-1 rounded-bl-lg" />
                    <div className="absolute bottom-0 right-0 w-8 h-8 border-b-4 border-r-4 border-primary-500 -mb-1 -mr-1 rounded-br-lg" />
                  </div>
                )}

                {scanningState === 'scanning' && (
                  <>
                    <motion.div 
                      className="absolute left-0 right-0 h-0.5 bg-primary-500 shadow-[0_0_8px_2px_rgba(var(--color-primary-500),0.8)]"
                      animate={{ top: ['10%', '90%', '10%'] }}
                      transition={{ duration: 2, repeat: Infinity, ease: "linear" }}
                    />
                    <Loader2 size={32} className="text-primary-500 animate-spin absolute" />
                  </>
                )}

                {scanningState === 'success' && (
                  <motion.div
                    initial={{ scale: 0 }}
                    animate={{ scale: 1 }}
                    className="w-16 h-16 bg-success-500 rounded-full flex items-center justify-center text-white"
                  >
                    <CheckCircle size={32} />
                  </motion.div>
                )}
              </div>

              <div className="text-center">
                {scanningState === 'idle' && (
                  <>
                    <p className="text-sm text-[var(--text-secondary)] mb-4">Point your camera at a restaurant's QR code to view their menu.</p>
                    <Button onClick={handleScan} className="w-full">
                      Simulate Scan
                    </Button>
                  </>
                )}
                {scanningState === 'scanning' && (
                  <p className="text-sm font-medium text-primary-500 animate-pulse">Scanning QR Code...</p>
                )}
                {scanningState === 'success' && (
                  <p className="text-sm font-medium text-success-500">Restaurant found! Redirecting...</p>
                )}
              </div>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  )
}
