import './globals.css'
import type { Metadata } from 'next'

export const metadata: Metadata = {
  title: 'Stillspace · Keep your apps. Reclaim your attention.',
  description: 'Gently pause short-form video feeds on-device using Android Accessibility without reading messages or personal content.',
}

export default function RootLayout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <html lang="en" className="dark">
      <body className="antialiased selection:bg-[#88C09E]/30 selection:text-current">
        {children}
      </body>
    </html>
  )
}
