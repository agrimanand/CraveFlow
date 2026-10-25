import { PageTransition } from '@/components/common'
import {
  Hero,
  CategorySection,
  RestaurantSection,
  HowItWorks,
  TrackingPreview,
  PromoBanner,
  Testimonials,
  PartnerSection,
  FinalCTA,
} from './landing'

export function Home() {
  return (
    <PageTransition>
      <Hero />
      <CategorySection />
      <RestaurantSection />
      <HowItWorks />
      <TrackingPreview />
      <PromoBanner />
      <Testimonials />
      <PartnerSection />
      <FinalCTA />
    </PageTransition>
  )
}
