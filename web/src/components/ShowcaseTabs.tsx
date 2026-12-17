"use client";

import { useState } from "react";
import { Check, Layers, LayoutGrid, Calendar, Flame, SlidersHorizontal } from "lucide-react";

type ScreenItem = {
  id: string;
  label: string;
  eyebrow: string;
  title: string;
  caption: string;
  image: string;
  alt: string;
  sourceFile: string;
  points: string[];
  tags: string[];
};

const SCREENS: ScreenItem[] = [
  {
    id: "home",
    label: "Home Spotlight",
    eyebrow: "01 / DISCOVERY FEED",
    title: "Flashbacks & smart buckets on first frame.",
    caption: "Real MediaStore indexing with zero mock clutter.",
    image: "/screen-home.png",
    alt: "Omoide Home Spotlight Screen",
    sourceFile: "HomeScreen.kt",
    points: [
      "On This Day & Everything decks computed live from device dates",
      "Instant Today, Yesterday, and Last 7 days triage buckets",
      "Direct utilities for Screenshots, Video Clips, and Full Albums",
    ],
    tags: ["HomeScreen.kt", "DeviceGalleryScanner", "Phase-1 Load"],
  },
  {
    id: "stamp",
    label: "Memory Board",
    eyebrow: "02 / POSTAGE STAMP + BOARD",
    title: "Every day pinned as a tactile stamp & split board.",
    caption: "Photos, locked voice memos, ambient sound & notes.",
    image: "/screen-calendar.png",
    alt: "Omoide Postage Stamp Calendar and Todays Board",
    sourceFile: "MuseumScreen.kt",
    points: [
      "Postage-stamp calendar tiles with handwritten Caveat memory labels",
      "Expandable Todays Board combining gallery captures, voice memo & soundtrack",
      "Biometric private-entry lock alongside shareable StampCardExporter output",
    ],
    tags: ["MuseumScreen.kt", "OmoideAudioRecorder", "Media3"],
  },
  {
    id: "grid",
    label: "Calendar Overview",
    eyebrow: "03 / MULTI-MONTH GRID",
    title: "Zoom out across months and spot unsorted days.",
    caption: "Smooth lazy grids powered by RGB_565 thumbnails.",
    image: "/screen-calendar-grid.png",
    alt: "Omoide Multi-Month Calendar Overview",
    sourceFile: "MuseumScreen.kt",
    points: [
      "Month-by-month progress pills showing sorted completion percentage",
      "Monochrome check badges highlight curated days in pure white contrast",
      "Zero crossfade stutter with Coil 3 INEXACT sizing & 128 MB disk cache",
    ],
    tags: ["SingletonImageLoader", "RGB_565", "LazyVerticalGrid"],
  },
  {
    id: "triage",
    label: "Swipe Triage",
    eyebrow: "04 / GESTURE CURATOR",
    title: "Keep what matters. Queue clutter in one swipe.",
    caption: "Tactile Keep / Delete feedback with instant undo.",
    image: "/screen-triage.png",
    alt: "Omoide Gesture Swipe Triage Screen",
    sourceFile: "SwipeTriageScreen.kt",
    points: [
      "Full-bleed monochrome deck with dynamic KEEP / DELETE overlay stamps",
      "Hardware-snappy drag physics plus accessible circular X / check controls",
      "Stages unwanted shots into a reversible Archive queue before MediaStore delete",
    ],
    tags: ["SwipeTriageScreen.kt", "Undo Stack", "Room v3"],
  },
  {
    id: "profile",
    label: "Streaks & Archive",
    eyebrow: "05 / HABITS & STORAGE",
    title: "Track daily streaks and reclaim camera-roll space.",
    caption: "Clear metrics without distracting neon gradients.",
    image: "/screen-profile.png",
    alt: "Omoide Profile Streaks and Archive Screen",
    sourceFile: "ProfileScreen.kt",
    points: [
      "High-contrast inverted white streak card paired with % sorted and GB saved",
      "Archive trash summary row showing queued file count and reclaimable space",
      "Monthly curation heatmap tracking active triage days cleanly",
    ],
    tags: ["ProfileScreen.kt", "DataStore Prefs", "Fts4 Search"],
  },
];

function TabIcon({ id }: { id: string }) {
  switch (id) {
    case "home":
      return <LayoutGrid className="h-3.5 w-3.5" />;
    case "stamp":
      return <Layers className="h-3.5 w-3.5" />;
    case "grid":
      return <Calendar className="h-3.5 w-3.5" />;
    case "triage":
      return <SlidersHorizontal className="h-3.5 w-3.5" />;
    default:
      return <Flame className="h-3.5 w-3.5" />;
  }
}

export function ShowcaseTabs() {
  const [activeId, setActiveId] = useState<string>(SCREENS[0].id);
  const current = SCREENS.find((item) => item.id === activeId) ?? SCREENS[0];

  return (
    <div className="space-y-8">
      {/* Selector Pills */}
      <div
        role="tablist"
        aria-label="Omoide application screens"
        className="flex flex-wrap gap-2"
      >
        {SCREENS.map((item) => {
          const isActive = item.id === current.id;
          return (
            <button
              key={item.id}
              type="button"
              role="tab"
              aria-selected={isActive}
              onClick={() => setActiveId(item.id)}
              className={`inline-flex items-center gap-2 rounded-full px-4 py-2 text-xs font-medium transition-all cursor-pointer ${
                isActive
                  ? "bg-white text-black shadow-[0_0_24px_rgba(255,255,255,0.2)]"
                  : "border border-white/15 bg-[#0e0e0e] text-[#9e9e9e] hover:border-white/35 hover:text-white"
              }`}
            >
              <TabIcon id={item.id} />
              <span>{item.label}</span>
            </button>
          );
        })}
      </div>

      {/* Active Screen Stage */}
      <div className="grid grid-cols-1 items-center gap-10 rounded-3xl border border-white/12 bg-[#080808] p-5 sm:p-10 lg:grid-cols-12">
        <div className="flex min-w-0 justify-center lg:col-span-5">
          <div className="relative w-full max-w-[290px]">
            <div className="pointer-events-none absolute -inset-4 rounded-[44px] bg-white/[0.04] blur-2xl" />
            <img
              key={current.image}
              src={current.image}
              alt={current.alt}
              className="relative w-full rounded-[36px] border border-white/15 shadow-2xl"
            />
          </div>
        </div>

        <div className="min-w-0 space-y-6 lg:col-span-7">
          <div className="space-y-3">
            <div className="flex flex-wrap items-center gap-3">
              <span className="font-mono text-xs tracking-widest text-[#9e9e9e]">
                {current.eyebrow}
              </span>
              <span className="rounded-full border border-white/15 bg-[#141414] px-2.5 py-0.5 font-mono text-[11px] text-white">
                {current.sourceFile}
              </span>
            </div>
            <h3 className="text-2xl font-bold tracking-tight text-white sm:text-3xl">
              {current.title}
            </h3>
            <p className="font-hand text-xl text-[#b5b5b5]">{current.caption}</p>
          </div>

          <ul className="space-y-3 border-t border-white/10 pt-5">
            {current.points.map((point) => (
              <li key={point} className="flex items-start gap-3 text-sm text-[#d4d4d4]">
                <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-white text-black">
                  <Check className="h-3 w-3 stroke-[3]" />
                </span>
                <span>{point}</span>
              </li>
            ))}
          </ul>

          <div className="flex flex-wrap gap-2 pt-2">
            {current.tags.map((tag) => (
              <span
                key={tag}
                className="rounded-lg border border-white/12 bg-[#111111] px-3 py-1.5 font-mono text-xs text-[#9e9e9e]"
              >
                {tag}
              </span>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
