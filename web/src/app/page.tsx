import {
  ArrowDown,
  ArrowUpRight,
  Cpu,
  Database,
  Fingerprint,
  Gauge,
  Layers,
  ShieldCheck,
  Terminal,
  Zap,
} from "lucide-react";
import { ShowcaseTabs } from "@/components/ShowcaseTabs";
import { CopySnippet } from "@/components/CopySnippet";

const GITHUB_URL = "https://github.com/aviisharma238/Omoide";

const ANDROID_BUILD_SNIPPET = `git clone https://github.com/aviisharma238/Omoide.git
cd Omoide

# Verify Kotlin core unit tests
./gradlew testDebugUnitTest --console=plain

# Build debug & 4.3 MiB R8-shrunk release APKs
./gradlew assembleDebug assembleRelease --console=plain`;

const STACK_SPECS = [
  { label: "Language & AGP", value: "Kotlin 2.3.20 · AGP 9.0.1" },
  { label: "UI Toolkit", value: "Jetpack Compose BOM 2026.03.01" },
  { label: "Navigation", value: "AndroidX Navigation3 1.0.1" },
  { label: "Local DB & Search", value: "Room 2.8.5 (Schema v3 + FTS4)" },
  { label: "Image Pipeline", value: "Coil 3.4.0 (25% RAM · 128 MB Disk)" },
  { label: "Media & Capture", value: "CameraX 1.7.0 · Media3 1.11.1" },
  { label: "Security & Prefs", value: "Biometric 1.4.0 · DataStore 1.3.0" },
  { label: "Release Artifact", value: "4.3 MiB R8 APK (minSdk 26 / targetSdk 36)" },
];

const BENTO_FEATURES = [
  {
    icon: Zap,
    tag: "TWO-PHASE INDEX",
    title: "Fast MediaStore startup without UI jank",
    description:
      "DeviceGalleryScanner loads recent photos first so the Home Spotlight renders immediately, then backfills older buckets in bounded Room chunks.",
  },
  {
    icon: Gauge,
    tag: "COIL 3 TUNED",
    title: "Hardware-friendly RGB_565 thumbnail cache",
    description:
      "SingletonImageLoader allocates 25% memory cache, 128 MB disk cache, Precision.INEXACT sizing, and zero-crossfade transitions for crisp 60fps scrolling.",
  },
  {
    icon: Database,
    tag: "ROOM v3 + FTS4",
    title: "Instant full-text search across every memory",
    description:
      "Notes, day labels, locations, and tags index directly into an on-device Room FTS4 virtual table—instant queries with zero network dependency.",
  },
  {
    icon: Layers,
    tag: "POSTAGE BOARD",
    title: "Visual diary + audio ambient layer",
    description:
      "Each calendar day unfolds into a tactile Todays Board pairing collage captures, locked voice memos, soundtrack playback, and handwritten captions.",
  },
  {
    icon: Fingerprint,
    tag: "PRIVATE VAULT",
    title: "Biometric guard & shareable stamp cards",
    description:
      "Protect sensitive voice memos behind BiometricPrompt verification and export high-contrast postage stamp memory cards directly via StampCardExporter.",
  },
  {
    icon: ShieldCheck,
    tag: "MINIFIED RELEASE",
    title: "Compact 4.3 MiB R8 release package",
    description:
      "Strict pure-monochrome Material 3 theme and R8 code/resource shrinking deliver the full CameraX, Media3, and Room engine in 4,542,541 bytes.",
  },
];

export default function HomePage() {
  return (
    <div className="relative min-h-screen overflow-x-clip bg-black text-white">
      {/* Subtle monochrome architectural grid behind hero */}
      <div className="pointer-events-none fixed inset-0 hairline-grid opacity-55" />

      {/* Top Navigation */}
      <header className="sticky top-0 z-50 border-b border-white/10 bg-black/80 backdrop-blur-md">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-3 px-4 py-3.5 sm:px-8">
          <a href="#" className="flex items-center gap-3">
            <img
              src="/logo.svg"
              alt="Omoide emblem"
              className="h-8 w-8 rounded-full border border-white/15"
            />
            <span className="text-base font-bold tracking-tight">OMOIDE</span>
            <span className="hidden rounded-full border border-white/15 bg-[#141414] px-2 py-0.5 font-mono text-[10px] text-[#9e9e9e] sm:inline-block">
              ANDROID
            </span>
          </a>

          <nav className="hidden items-center gap-7 text-xs font-medium text-[#9e9e9e] md:flex">
            <a href="#screens" className="transition hover:text-white">
              Screens
            </a>
            <a href="#architecture" className="transition hover:text-white">
              Performance
            </a>
            <a href="#specs" className="transition hover:text-white">
              Stack
            </a>
            <a href="#build" className="transition hover:text-white">
              Build
            </a>
          </nav>

          <a
            href={GITHUB_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1.5 rounded-full bg-white px-4 py-2 text-xs font-semibold text-black transition hover:bg-[#e5e5e5]"
          >
            <span>GitHub Repo</span>
            <ArrowUpRight className="h-3.5 w-3.5" />
          </a>
        </div>
      </header>

      <main className="relative z-10">
        {/* Hero Section */}
        <section className="mx-auto max-w-6xl px-4 pb-20 pt-12 sm:px-8 sm:pt-20">
          <div className="grid grid-cols-1 items-center gap-12 lg:grid-cols-12 lg:gap-14">
            <div className="min-w-0 space-y-7 lg:col-span-6">
              <div className="inline-flex items-center gap-2 rounded-full border border-white/15 bg-[#0e0e0e] px-3 py-1.5">
                <span className="h-1.5 w-1.5 shrink-0 rounded-full bg-white" />
                <span className="font-mono text-[10px] uppercase tracking-wider text-[#d4d4d4] sm:text-[11px] sm:tracking-widest">
                  Pure Black &amp; White Android Gallery
                </span>
              </div>

              <h1 className="text-[34px] font-extrabold leading-[1.06] tracking-tight sm:text-5xl lg:text-6xl">
                A quiet monochrome museum for every photo you keep.
              </h1>

              <p className="max-w-xl text-base leading-relaxed text-[#9e9e9e] sm:text-lg">
                Omoide transforms chaotic camera rolls into an intentional
                black-and-white workspace: swipe through clutter in seconds, pin
                daily highlights onto postage-stamp boards, and search every
                memory offline.
              </p>

              <div className="flex flex-wrap items-center gap-3 pt-1">
                <a
                  href="#screens"
                  className="inline-flex items-center gap-2 rounded-full bg-white px-6 py-3 text-sm font-semibold text-black transition hover:bg-[#e5e5e5]"
                >
                  <span>Explore Screens</span>
                  <ArrowDown className="h-4 w-4" />
                </a>
                <a
                  href={GITHUB_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-2 rounded-full border border-white/20 bg-[#0d0d0d] px-6 py-3 text-sm font-medium text-white transition hover:border-white/50 hover:bg-[#161616]"
                >
                  <span>Source Code</span>
                  <ArrowUpRight className="h-4 w-4" />
                </a>
              </div>

              <div className="flex flex-wrap gap-2 pt-3">
                {[
                  "Kotlin 2.3.20",
                  "Compose BOM 2026.03",
                  "Room FTS4",
                  "Coil 3",
                  "4.3 MiB R8 APK",
                ].map((chip) => (
                  <span
                    key={chip}
                    className="rounded-full border border-white/12 bg-[#0e0e0e] px-3 py-1 font-mono text-[11px] text-[#9e9e9e]"
                  >
                    {chip}
                  </span>
                ))}
              </div>
            </div>

            {/* Hero 3-Phone Triptych */}
            <div className="min-w-0 lg:col-span-6">
              <div className="relative mx-auto grid max-w-lg grid-cols-3 items-center gap-3 sm:gap-4">
                <div className="pointer-events-none absolute -inset-6 rounded-full bg-white/[0.04] blur-3xl" />

                <div className="relative translate-y-4">
                  <img
                    src="/screen-home.png"
                    alt="Omoide Home Spotlight mockup"
                    className="w-full rounded-[24px] border border-white/15 shadow-2xl"
                  />
                </div>

                <div className="relative z-10 -translate-y-2 scale-[1.06]">
                  <img
                    src="/screen-calendar.png"
                    alt="Omoide Postage Stamp Board mockup"
                    className="w-full rounded-[26px] border border-white/30 shadow-[0_24px_70px_rgba(0,0,0,0.95)]"
                  />
                </div>

                <div className="relative translate-y-4">
                  <img
                    src="/screen-profile.png"
                    alt="Omoide Profile Archive mockup"
                    className="w-full rounded-[24px] border border-white/15 shadow-2xl"
                  />
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Interactive Screen Explorer */}
        <section
          id="screens"
          className="border-t border-white/10 bg-[#050505] py-20"
        >
          <div className="mx-auto max-w-6xl space-y-10 px-5 sm:px-8">
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
              <div className="space-y-2">
                <span className="font-mono text-xs tracking-widest text-[#9e9e9e]">
                  INTERFACE TOUR
                </span>
                <h2 className="text-3xl font-bold tracking-tight sm:text-4xl">
                  Designed for speed, restraint, and daily ritual.
                </h2>
              </div>
              <p className="font-hand text-xl text-[#9e9e9e]">
                Tap a surface below to inspect every tab
              </p>
            </div>

            <ShowcaseTabs />
          </div>
        </section>

        {/* Performance & Engineering Bento */}
        <section id="architecture" className="border-t border-white/10 py-20">
          <div className="mx-auto max-w-6xl space-y-12 px-5 sm:px-8">
            <div className="max-w-2xl space-y-3">
              <span className="font-mono text-xs tracking-widest text-[#9e9e9e]">
                PERFORMANCE ARCHITECTURE
              </span>
              <h2 className="text-3xl font-bold tracking-tight sm:text-4xl">
                Built to scroll thousands of photos with zero demo baggage.
              </h2>
              <p className="text-sm leading-relaxed text-[#9e9e9e] sm:text-base">
                Every pixel in Omoide is backed by real device MediaStore data,
                bounded database writes, and aggressive release minification.
              </p>
            </div>

            <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
              {BENTO_FEATURES.map((feature) => {
                const Icon = feature.icon;
                return (
                  <div
                    key={feature.title}
                    className="group flex flex-col justify-between rounded-3xl border border-white/12 bg-[#0a0a0a] p-6 transition hover:border-white/30"
                  >
                    <div className="space-y-4">
                      <div className="flex items-center justify-between">
                        <div className="flex h-10 w-10 items-center justify-center rounded-2xl border border-white/15 bg-[#141414] text-white transition group-hover:bg-white group-hover:text-black">
                          <Icon className="h-5 w-5" />
                        </div>
                        <span className="font-mono text-[10px] tracking-widest text-[#9e9e9e]">
                          {feature.tag}
                        </span>
                      </div>
                      <h3 className="text-lg font-semibold text-white">
                        {feature.title}
                      </h3>
                      <p className="text-sm leading-relaxed text-[#9e9e9e]">
                        {feature.description}
                      </p>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        </section>

        {/* Technical Stack Table + Build Commands */}
        <section
          id="specs"
          className="border-t border-white/10 bg-[#050505] py-20"
        >
          <div className="mx-auto grid max-w-6xl grid-cols-1 gap-12 px-4 sm:px-8 lg:grid-cols-12">
            <div className="min-w-0 space-y-6 lg:col-span-6">
              <div className="space-y-2">
                <div className="inline-flex items-center gap-2 font-mono text-xs tracking-widest text-[#9e9e9e]">
                  <Cpu className="h-3.5 w-3.5" />
                  <span>ANDROID STACK</span>
                </div>
                <h2 className="text-2xl font-bold tracking-tight sm:text-3xl">
                  Modern Android dependencies, pinned via version catalog.
                </h2>
              </div>

              <div className="divide-y divide-white/10 overflow-hidden rounded-2xl border border-white/12 bg-[#0a0a0a]">
                {STACK_SPECS.map((row) => (
                  <div
                    key={row.label}
                    className="flex flex-col justify-between gap-1 px-4 py-3 sm:flex-row sm:items-center"
                  >
                    <span className="text-xs text-[#9e9e9e]">{row.label}</span>
                    <span className="font-mono text-xs text-white">
                      {row.value}
                    </span>
                  </div>
                ))}
              </div>
            </div>

            <div id="build" className="min-w-0 space-y-6 lg:col-span-6">
              <div className="space-y-2">
                <div className="inline-flex items-center gap-2 font-mono text-xs tracking-widest text-[#9e9e9e]">
                  <Terminal className="h-3.5 w-3.5" />
                  <span>CLONE &amp; VERIFY</span>
                </div>
                <h2 className="text-2xl font-bold tracking-tight sm:text-3xl">
                  Build from source in three commands.
                </h2>
              </div>

              <CopySnippet
                label="Gradle CLI (Android)"
                command={ANDROID_BUILD_SNIPPET}
              />

              <div className="rounded-2xl border border-white/12 bg-[#0a0a0a] p-5">
                <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
                  <div className="min-w-0 space-y-1.5">
                    <div className="font-mono text-[11px] uppercase tracking-wider text-[#9e9e9e]">
                      Deploy This Showcase on Vercel
                    </div>
                    <p className="text-sm leading-relaxed text-[#d4d4d4]">
                      Import{" "}
                      <span className="font-mono text-white">
                        aviisharma238/Omoide
                      </span>{" "}
                      and set{" "}
                      <span className="inline-block whitespace-nowrap rounded bg-white px-2 py-0.5 font-mono text-xs font-medium text-black">
                        Root Directory = web
                      </span>
                      .
                    </p>
                  </div>
                  <a
                    href={GITHUB_URL}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex shrink-0 items-center gap-1.5 rounded-full bg-white px-4 py-2 text-xs font-semibold text-black transition hover:bg-[#e5e5e5]"
                  >
                    <span>Open Repo</span>
                    <ArrowUpRight className="h-3.5 w-3.5" />
                  </a>
                </div>
              </div>
            </div>
          </div>
        </section>
      </main>

      {/* Minimal Monochrome Footer */}
      <footer className="relative z-10 border-t border-white/10 bg-black py-10">
        <div className="mx-auto flex max-w-6xl flex-col items-start justify-between gap-6 px-5 sm:flex-row sm:items-center sm:px-8">
          <div className="flex items-center gap-3">
            <img
              src="/logo.svg"
              alt="Omoide emblem"
              className="h-7 w-7 rounded-full border border-white/15"
            />
            <div>
              <div className="text-sm font-bold tracking-tight">OMOIDE</div>
              <div className="font-mono text-[11px] text-[#9e9e9e]">
                Monochrome Android Photo Museum · minSdk 26 · targetSdk 36
              </div>
            </div>
          </div>

          <div className="flex items-center gap-6 text-xs text-[#9e9e9e]">
            <a href="#screens" className="transition hover:text-white">
              Screens
            </a>
            <a href="#architecture" className="transition hover:text-white">
              Performance
            </a>
            <a
              href={GITHUB_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1 font-medium text-white transition hover:underline"
            >
              <span>GitHub</span>
              <ArrowUpRight className="h-3.5 w-3.5" />
            </a>
          </div>
        </div>
      </footer>
    </div>
  );
}
