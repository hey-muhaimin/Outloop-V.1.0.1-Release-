'use client'

import React, { useState, useEffect } from 'react'
import {
  Shield,
  Smartphone,
  Sparkles,
  CheckCircle2,
  Zap,
  BarChart3,
  Moon,
  Sun,
  Play,
  RotateCcw,
  ChevronRight,
  Globe,
  Download
} from 'lucide-react'

export default function LandingPage() {
  const [darkMode, setDarkMode] = useState(true)
  const [activeTab, setActiveTab] = useState<'home' | 'insights' | 'apps'>('home')
  const [toastMessage, setToastMessage] = useState<string | null>(null)

  useEffect(() => {
    if (darkMode) {
      document.documentElement.classList.add('dark')
    } else {
      document.documentElement.classList.remove('dark')
    }
  }, [darkMode])

  const showToast = (msg: string) => {
    setToastMessage(msg)
    setTimeout(() => setToastMessage(null), 2500)
  }

  return (
    <div className="min-h-screen flex flex-col transition-colors duration-300">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-[#1E1E1E] text-[#F7F5F0] px-5 py-3 rounded-2xl shadow-2xl border border-white/10 text-sm font-medium animate-bounce flex items-center gap-3">
          <Sparkles className="w-4 h-4 text-[#F6AD55]" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Navigation */}
      <header className="sticky top-0 z-40 backdrop-blur-xl bg-[#F7F5F0]/80 dark:bg-[#121212]/80 border-b border-black/5 dark:border-white/10 transition-colors">
        <div className="max-w-7xl mx-auto px-6 h-20 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-2xl bg-[#121212] dark:bg-[#F7F5F0] text-[#F7F5F0] dark:text-[#121212] flex items-center justify-center font-bold text-xl shadow-lg">
              <span className="w-4 h-4 rounded-full border-2 border-current border-t-transparent animate-spin" style={{ animationDuration: '6s' }} />
            </div>
            <span className="font-extrabold text-xl tracking-tight">stillspace</span>
          </div>

          <nav className="hidden md:flex items-center gap-8 text-sm font-semibold text-[#666666] dark:text-[#999999]">
            <a href="#features" className="hover:text-[#F6AD55] transition-colors">Features</a>
            <a href="#simulator" className="hover:text-[#F6AD55] transition-colors">Interactive Demo</a>
            <a href="#privacy" className="hover:text-[#F6AD55] transition-colors">100% Privacy</a>
            <a href="#insights" className="hover:text-[#F6AD55] transition-colors">Calm Insights</a>
          </nav>

          <div className="flex items-center gap-4">
            <button
              onClick={() => setDarkMode(!darkMode)}
              className="w-10 h-10 rounded-full flex items-center justify-center bg-black/5 dark:bg-white/10 hover:scale-105 transition-all text-[#1A1A1A] dark:text-[#F7F5F0]"
              aria-label="Toggle theme"
            >
              {darkMode ? <Sun className="w-5 h-5 text-[#F6AD55]" /> : <Moon className="w-5 h-5 text-[#121212]" />}
            </button>

            <a
              href="#download"
              className="hidden sm:inline-flex items-center gap-2 bg-[#121212] dark:bg-[#F7F5F0] text-[#F7F5F0] dark:text-[#121212] font-semibold px-5 py-2.5 rounded-full shadow-lg hover:opacity-90 transition-all text-sm"
            >
              <Download className="w-4 h-4" />
              <span>Get APK</span>
            </a>
          </div>
        </div>
      </header>

      {/* Hero Section */}
      <section className="relative pt-20 pb-32 px-6 overflow-hidden">
        <div className="absolute inset-0 -z-10 opacity-30 dark:opacity-20 pointer-events-none">
          <div className="absolute top-1/4 left-1/2 -translate-x-1/2 w-[600px] h-[600px] bg-gradient-to-tr from-[#88C09E]/30 to-[#F6AD55]/20 rounded-full blur-3xl" />
        </div>

        <div className="max-w-7xl mx-auto grid lg:grid-cols-12 gap-12 items-center">
          <div className="lg:col-span-7 flex flex-col items-start text-left">
            <div className="inline-flex items-center gap-2 px-4 py-1.5 rounded-full bg-[#88C09E]/20 text-[#88C09E] text-xs font-bold uppercase tracking-wider mb-6 border border-[#88C09E]/30">
              <Sparkles className="w-3.5 h-3.5" />
              <span>Mindful Digital Wellbeing for Android</span>
            </div>

            <h1 className="text-5xl sm:text-6xl lg:text-7xl font-extrabold tracking-tight leading-[1.08] mb-6">
              Keep your apps. <br />
              <span className="text-transparent bg-clip-text bg-gradient-to-r from-[#F6AD55] to-[#88C09E]">
                Reclaim your attention.
              </span>
            </h1>

            <p className="text-lg sm:text-xl text-[#666666] dark:text-[#999999] font-normal leading-relaxed max-w-xl mb-10">
              Stillspace gently pauses short-form video feeds on-device using Android Accessibility without ever reading your messages or personal content.
            </p>

            <div className="flex flex-wrap items-center gap-4 w-full sm:w-auto">
              <a
                href="#download"
                className="w-full sm:w-auto inline-flex items-center justify-center gap-3 bg-[#F6AD55] text-[#121212] font-bold px-8 py-4 rounded-full shadow-xl hover:scale-105 transition-all text-base"
              >
                <Download className="w-5 h-5" />
                <span>Download Stillspace v1.0.1</span>
              </a>

              <a
                href="#simulator"
                className="w-full sm:w-auto inline-flex items-center justify-center gap-2 bg-black/5 dark:bg-white/10 font-semibold px-7 py-4 rounded-full hover:bg-black/10 dark:hover:bg-white/20 transition-all text-base"
              >
                <span>Try Live Simulator</span>
                <ChevronRight className="w-4 h-4" />
              </a>
            </div>

            <div className="grid grid-cols-3 gap-6 mt-14 pt-10 border-t border-black/10 dark:border-white/10 w-full max-w-lg">
              <div>
                <div className="text-2xl sm:text-3xl font-extrabold">100%</div>
                <div className="text-xs text-[#666666] dark:text-[#999999] mt-1">On-Device Processing</div>
              </div>
              <div>
                <div className="text-2xl sm:text-3xl font-extrabold">0 Bytes</div>
                <div className="text-xs text-[#666666] dark:text-[#999999] mt-1">Cloud Data Sent</div>
              </div>
              <div>
                <div className="text-2xl sm:text-3xl font-extrabold">4+ Apps</div>
                <div className="text-xs text-[#666666] dark:text-[#999999] mt-1">Shorts & Reels Guarded</div>
              </div>
            </div>
          </div>

          {/* Interactive Phone Mockup Preview */}
          <div className="lg:col-span-5 flex justify-center">
            <div className="relative w-full max-w-[340px] h-[680px] bg-[#121212] rounded-[44px] p-3 shadow-2xl border-4 border-[#222222]">
              <div className="absolute top-6 left-1/2 -translate-x-1/2 w-32 h-5 bg-black rounded-full z-20" />
              
              <div className="relative w-full h-full bg-[#F7F5F0] dark:bg-[#121212] rounded-[36px] overflow-hidden flex flex-col">
                {/* Status Bar */}
                <div className="pt-4 px-6 flex justify-between items-center text-xs font-bold opacity-60">
                  <span>9:41</span>
                  <div className="flex gap-1.5 items-center">
                    <span className="w-2 h-2 rounded-full bg-[#88C09E]" />
                    <span>5G</span>
                  </div>
                </div>

                {/* App Screen Content */}
                <div className="flex-1 p-6 flex flex-col justify-between overflow-y-auto">
                  <div>
                    <div className="flex justify-between items-center mb-6">
                      <div>
                        <div className="text-xs font-semibold text-[#666666] dark:text-[#999999]">Friday, November 20</div>
                        <h2 className="text-2xl font-extrabold tracking-tight">Today</h2>
                      </div>
                      <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#88C09E]/20 text-[#88C09E] text-xs font-bold">
                        <span className="w-1.5 h-1.5 rounded-full bg-[#88C09E] animate-pulse" />
                        Focus active
                      </span>
                    </div>

                    {/* Ring Counter Card */}
                    <div className="glass-card rounded-3xl p-5 mb-5 flex items-center gap-4">
                      <div className="relative w-20 h-20 flex items-center justify-center">
                        <svg className="w-full h-full transform -rotate-90">
                          <circle cx="40" cy="40" r="34" stroke="currentColor" strokeWidth="7" className="text-black/10 dark:text-white/10 fill-none" />
                          <circle cx="40" cy="40" r="34" stroke="currentColor" strokeWidth="7" strokeDasharray="213" strokeDashoffset="45" className="text-[#F6AD55] fill-none" />
                        </svg>
                        <div className="absolute inset-0 flex items-center justify-center font-extrabold text-2xl">4</div>
                      </div>
                      <div>
                        <div className="font-bold text-sm">feeds paused today</div>
                        <div className="text-xs text-[#666666] dark:text-[#999999] mt-1">~11 min est. time reclaimed</div>
                      </div>
                    </div>

                    {/* Protection Switch Card */}
                    <div className="glass-card rounded-2xl p-4 mb-4 flex items-center justify-between">
                      <div className="flex items-center gap-3">
                        <div className="w-9 h-9 rounded-xl bg-[#88C09E]/20 text-[#88C09E] flex items-center justify-center font-bold">✓</div>
                        <div>
                          <div className="font-bold text-sm">Guard is on</div>
                          <div className="text-xs text-[#666666] dark:text-[#999999]">Protecting 3 apps</div>
                        </div>
                      </div>
                      <div className="w-12 h-6 bg-[#88C09E] rounded-full p-1 flex items-center justify-end">
                        <div className="w-4 h-4 bg-white rounded-full shadow-md" />
                      </div>
                    </div>
                  </div>

                  {/* Bottom Navigation */}
                  <div className="glass-card rounded-2xl p-2 flex justify-around items-center">
                    <button onClick={() => setActiveTab('home')} className={`p-2 rounded-xl text-xs font-bold flex flex-col items-center gap-1 ${activeTab === 'home' ? 'bg-black/10 dark:bg-white/10 text-[#F6AD55]' : 'text-[#666666] dark:text-[#999999]'}`}>
                      <Play className="w-4 h-4" />
                      <span>Home</span>
                    </button>
                    <button onClick={() => setActiveTab('insights')} className={`p-2 rounded-xl text-xs font-bold flex flex-col items-center gap-1 ${activeTab === 'insights' ? 'bg-black/10 dark:bg-white/10 text-[#F6AD55]' : 'text-[#666666] dark:text-[#999999]'}`}>
                      <BarChart3 className="w-4 h-4" />
                      <span>Insights</span>
                    </button>
                    <button onClick={() => setActiveTab('apps')} className={`p-2 rounded-xl text-xs font-bold flex flex-col items-center gap-1 ${activeTab === 'apps' ? 'bg-black/10 dark:bg-white/10 text-[#F6AD55]' : 'text-[#666666] dark:text-[#999999]'}`}>
                      <Smartphone className="w-4 h-4" />
                      <span>Apps</span>
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Interactive Simulator Section */}
      <section id="simulator" className="py-24 px-6 bg-black/5 dark:bg-white/[0.02] border-y border-black/5 dark:border-white/10">
        <div className="max-w-5xl mx-auto">
          <div className="text-center max-w-2xl mx-auto mb-16">
            <h2 className="text-3xl sm:text-4xl font-extrabold mb-4">Experience the Mindful Pause</h2>
            <p className="text-[#666666] dark:text-[#999999]">
              See how Stillspace steps in when a short-form video feed opens. Test the live interactive overlay simulation below.
            </p>
          </div>

          <div className="relative w-full max-w-md mx-auto h-[600px] bg-[#1A1A1A] rounded-[40px] p-4 shadow-2xl border border-white/10 overflow-hidden flex flex-col items-center justify-center">
            {/* Simulated Feed Background */}
            <div className="absolute inset-0 bg-gradient-to-b from-[#121212] via-[#222222] to-[#121212] opacity-80 flex flex-col justify-between p-8 text-white/30">
              <div className="h-20 bg-white/5 rounded-2xl w-full animate-pulse" />
              <div className="h-96 bg-white/5 rounded-3xl w-full animate-pulse" />
            </div>

            {/* Simulated Accessibility Overlay Shield */}
            <div className="absolute inset-x-4 bottom-4 top-12 bg-[#F7F5F0]/95 dark:bg-[#1A1A1A]/95 backdrop-blur-2xl rounded-[32px] p-6 shadow-2xl border border-white/20 flex flex-col justify-between z-10">
              <div>
                <div className="flex justify-between items-center mb-8">
                  <div className="flex items-center gap-2">
                    <span className="w-3 h-3 rounded-full bg-[#88C09E] animate-ping" />
                    <span className="text-xs font-bold uppercase tracking-wider text-[#666666] dark:text-[#999999]">Stillspace Guard Active</span>
                  </div>
                  <span className="text-xs font-mono px-2.5 py-1 rounded-full bg-black/5 dark:bg-white/10">YouTube Shorts</span>
                </div>

                <div className="text-center py-8">
                  <div className="w-16 h-16 mx-auto mb-6 rounded-full bg-[#88C09E]/20 text-[#88C09E] flex items-center justify-center">
                    <Sparkles className="w-8 h-8" />
                  </div>
                  <h3 className="text-2xl font-extrabold mb-2">Take a moment.</h3>
                  <p className="text-sm text-[#666666] dark:text-[#999999] max-w-xs mx-auto">
                    Is this what you came here for? You can return to your intention or allow the feed just for now.
                  </p>
                </div>
              </div>

              <div className="flex flex-col gap-3">
                <button
                  onClick={() => showToast('Returned to your intention! Guard successful.')}
                  className="w-full py-4 rounded-2xl bg-[#F6AD55] text-[#121212] font-bold text-base shadow-lg hover:scale-[1.02] transition-transform flex items-center justify-center gap-2"
                >
                  <RotateCcw className="w-5 h-5" />
                  <span>Return to my intention</span>
                </button>

                <div className="grid grid-cols-2 gap-3">
                  <button
                    onClick={() => showToast('Allowed once. Feed opens normally.')}
                    className="py-3 rounded-2xl bg-black/5 dark:bg-white/10 font-semibold text-sm hover:bg-black/10 dark:hover:bg-white/20 transition-all"
                  >
                    Allow once
                  </button>
                  <button
                    onClick={() => showToast('Snoozed for 15 minutes.')}
                    className="py-3 rounded-2xl bg-black/5 dark:bg-white/10 font-semibold text-sm hover:bg-black/10 dark:hover:bg-white/20 transition-all"
                  >
                    Snooze 15 min
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Feature Grid */}
      <section id="features" className="py-28 px-6">
        <div className="max-w-7xl mx-auto">
          <div className="text-center max-w-2xl mx-auto mb-20">
            <h2 className="text-3xl sm:text-5xl font-extrabold tracking-tight mb-4">Engineered for Calm Focus</h2>
            <p className="text-[#666666] dark:text-[#999999] text-lg">
              Everything you need to break algorithmic loops without losing access to the essential tools on your phone.
            </p>
          </div>

          <div className="grid md:grid-cols-3 gap-8">
            <div className="glass-card glass-card-hover rounded-3xl p-8 flex flex-col justify-between">
              <div>
                <div className="w-14 h-14 rounded-2xl bg-[#88C09E]/20 text-[#88C09E] flex items-center justify-center mb-6">
                  <Zap className="w-7 h-7" />
                </div>
                <h3 className="text-xl font-bold mb-3">On-Device Detection</h3>
                <p className="text-[#666666] dark:text-[#999999] text-sm leading-relaxed">
                  Uses Android Accessibility Service locally to recognize when YouTube Shorts, Instagram Reels, or Facebook Watch open instantly.
                </p>
              </div>
              <div className="mt-8 pt-6 border-t border-black/5 dark:border-white/10 text-xs font-semibold text-[#88C09E] flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4" />
                <span>Zero background lag</span>
              </div>
            </div>

            <div className="glass-card glass-card-hover rounded-3xl p-8 flex flex-col justify-between">
              <div>
                <div className="w-14 h-14 rounded-2xl bg-[#F6AD55]/20 text-[#F6AD55] flex items-center justify-center mb-6">
                  <Shield className="w-7 h-7" />
                </div>
                <h3 className="text-xl font-bold mb-3">100% Private & Local</h3>
                <p className="text-[#666666] dark:text-[#999999] text-sm leading-relaxed">
                  Your browsing data, daily pause counts, and preferences never leave your device. No cloud account required.
                </p>
              </div>
              <div className="mt-8 pt-6 border-t border-black/5 dark:border-white/10 text-xs font-semibold text-[#F6AD55] flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4" />
                <span>No password or message reading</span>
              </div>
            </div>

            <div className="glass-card glass-card-hover rounded-3xl p-8 flex flex-col justify-between">
              <div>
                <div className="w-14 h-14 rounded-2xl bg-[#88C09E]/20 text-[#88C09E] flex items-center justify-center mb-6">
                  <BarChart3 className="w-7 h-7" />
                </div>
                <h3 className="text-xl font-bold mb-3">Calm Insights</h3>
                <p className="text-[#666666] dark:text-[#999999] text-sm leading-relaxed">
                  Celebrate focus wins and see your daily rhythm with interactive charts that track how many hours of attention you reclaim.
                </p>
              </div>
              <div className="mt-8 pt-6 border-t border-black/5 dark:border-white/10 text-xs font-semibold text-[#88C09E] flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4" />
                <span>Weekly & monthly rhythm</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Download CTA Section */}
      <section id="download" className="py-24 px-6 bg-[#121212] text-[#F7F5F0] relative overflow-hidden">
        <div className="absolute inset-0 opacity-10 pointer-events-none bg-[radial-gradient(#88C09E_1px,transparent_1px)] [background-size:24px_24px]" />
        
        <div className="max-w-4xl mx-auto text-center relative z-10">
          <div className="inline-flex items-center gap-2 px-4 py-1.5 rounded-full bg-[#88C09E]/20 text-[#88C09E] text-xs font-bold uppercase tracking-wider mb-6">
            Ready to disconnect?
          </div>
          <h2 className="text-4xl sm:text-5xl font-extrabold tracking-tight mb-6">
            Get Stillspace Today
          </h2>
          <p className="text-[#999999] text-lg mb-10 max-w-xl mx-auto">
            Download the signed APK v1.0.1 directly or explore the complete project source on GitHub.
          </p>
          <div className="flex flex-wrap justify-center gap-4">
            <a
              href="/build-output/outloop-release.apk"
              className="inline-flex items-center gap-3 bg-[#F6AD55] text-[#121212] font-bold px-8 py-4 rounded-full shadow-2xl hover:scale-105 transition-all text-base"
            >
              <Download className="w-5 h-5" />
              <span>Download Release APK</span>
            </a>
            <a
              href="https://github.com/hey-muhaimin/Outloop-V.1.0.1-Release-"
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-3 bg-white/10 text-white font-semibold px-8 py-4 rounded-full hover:bg-white/20 transition-all text-base"
            >
              <Globe className="w-5 h-5" />
              <span>View Source on GitHub</span>
            </a>
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="py-12 px-6 border-t border-black/5 dark:border-white/10 text-sm text-[#666666] dark:text-[#999999]">
        <div className="max-w-7xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-6">
          <div className="flex items-center gap-3">
            <div className="w-8 h-8 rounded-xl bg-[#121212] dark:bg-[#F7F5F0] text-[#F7F5F0] dark:text-[#121212] flex items-center justify-center font-bold text-sm">
              S
            </div>
            <span className="font-bold text-[#1A1A1A] dark:text-[#F7F5F0]">Stillspace</span>
            <span>· Keep your apps. Reclaim your attention.</span>
          </div>

          <div className="flex items-center gap-6">
            <a href="https://suprbuild.com/privacy" className="hover:text-[#F6AD55] transition-colors">Privacy Policy</a>
            <a href="#features" className="hover:text-[#F6AD55] transition-colors">Terms</a>
            <a href="https://github.com/hey-muhaimin/Outloop-V.1.0.1-Release-" className="hover:text-[#F6AD55] transition-colors">GitHub</a>
          </div>
        </div>
      </footer>
    </div>
  )
}
