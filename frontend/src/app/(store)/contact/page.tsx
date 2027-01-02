import Link from "next/link";
import { ArrowUpRight, MessageCircle } from "lucide-react";
import { ContactDetails } from "@/components/contact-details";

export const metadata = { title: "Contact" };

export default function ContactPage() {
  return <section className="page-wrap contact-page">
    <div className="contact-hero"><div className="contact-hero-copy"><span className="eyebrow">Crafttory · a premium gifting studio</span><h1>Let’s make it<br /><em>thoughtful.</em></h1><p>Have a question about a gift or want help with a personal arrangement? Tell us who you’re celebrating and what you have in mind.</p><Link className="text-link" href="/enquiry">Start a custom gifting enquiry <ArrowUpRight size={16} /></Link></div><div className="contact-hero-note"><span>Dear you,</span><strong>What would make<br />their day?</strong><small>— a little note from Crafttory</small></div></div>
    <div className="contact-grid">
      <ContactDetails />
      <div className="contact-card"><MessageCircle /><span className="eyebrow">A bespoke something</span><h2>Have a moment<br />in mind?</h2><p>Share a few details in our enquiry form. We’ll personally help you make it just right.</p><Link className="text-link" href="/enquiry">Start an enquiry <ArrowUpRight size={16} /></Link></div>
    </div>
    <p className="contact-signoff">Thoughtful replies, with care. We’ll be in touch as soon as we can.</p>
  </section>;
}
