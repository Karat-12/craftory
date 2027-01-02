import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: {
    default: "Crafttory — Thoughtfully considered. Lovingly put together.",
    template: "%s | Crafttory",
  },
  description: "A premium gifting studio for thoughtful gifts, considered hampers and personal arrangements.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="en" data-scroll-behavior="smooth">
      <body><a className="skip-link" href="#main-content">Skip to content</a>{children}</body>
    </html>
  );
}
