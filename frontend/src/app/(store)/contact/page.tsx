import Link from "next/link";
import { ArrowUpRight, MessageCircle } from "lucide-react";
import { ContactDetails } from "@/components/contact-details";

export const metadata = { title: "Contact | Crafttory" };

export default function ContactPage() {
  return <section className="page-wrap contact-page">
    <div className="page-intro"><span className="eyebrow">We’re listening</span><h1>Let’s make it<br /><em>thoughtful.</em></h1><p>Not sure where to start? Tell us who you’re celebrating and what you have in mind. We’ll take it from there, together.</p></div>
    <div className="contact-grid">
      <ContactDetails />
      <div className="contact-card"><MessageCircle /><span className="eyebrow">A bespoke something</span><h2>Have a moment<br />in mind?</h2><p>Share a few details in our enquiry form. We’ll personally help you make it just right.</p><Link className="text-link" href="/enquiry">Start an enquiry <ArrowUpRight size={16} /></Link></div>
    </div>
    <p className="contact-signoff">Small studio, thoughtful replies. We’ll be in touch as soon as we can.</p>
  </section>;
}
