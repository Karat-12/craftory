import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: {
    default: "Crafttory — Thoughtfully made, joyfully given",
    template: "%s | Crafttory",
  },
  description: "Thoughtful gifts, beautifully gathered and wrapped with intention. Make someone feel remembered.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="en" data-scroll-behavior="smooth">
      <body><a className="skip-link" href="#main-content">Skip to content</a>{children}</body>
    </html>
  );
}
