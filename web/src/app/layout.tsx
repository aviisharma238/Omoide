import type { Metadata } from "next";
import { Plus_Jakarta_Sans, Caveat, JetBrains_Mono } from "next/font/google";
import "./globals.css";

const plusJakarta = Plus_Jakarta_Sans({
  subsets: ["latin"],
  weight: ["400", "500", "600", "700", "800"],
  variable: "--font-plus-jakarta",
  display: "swap",
});

const caveat = Caveat({
  subsets: ["latin"],
  weight: ["500", "600", "700"],
  variable: "--font-caveat",
  display: "swap",
});

const jetbrainsMono = JetBrains_Mono({
  subsets: ["latin"],
  weight: ["400", "500", "600"],
  variable: "--font-jetbrains-mono",
  display: "swap",
});

export const metadata: Metadata = {
  metadataBase: new URL("https://omoide-app.vercel.app"),
  title: "Omoide — Monochrome Android Photo Museum",
  description:
    "Pure black & white Android photo gallery, swipe curator, and postage-stamp daily memory board built with Kotlin, Jetpack Compose, Room FTS4, and Coil 3.",
  icons: {
    icon: "/logo.svg",
  },
  openGraph: {
    title: "Omoide — Monochrome Android Photo Museum",
    description:
      "Curate every memory in pure black & white. Offline-first Android gallery with swipe triage, postage-stamp boards, and two-phase MediaStore indexing.",
    images: ["/og-image.png"],
    type: "website",
  },
  twitter: {
    card: "summary_large_image",
    title: "Omoide — Monochrome Android Photo Museum",
    description:
      "Curate every memory in pure black & white. Built with Kotlin, Jetpack Compose, and Room FTS4.",
    images: ["/og-image.png"],
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="en"
      className={`${plusJakarta.variable} ${caveat.variable} ${jetbrainsMono.variable}`}
    >
      <body className="min-h-screen bg-black text-white antialiased">
        {children}
      </body>
    </html>
  );
}
