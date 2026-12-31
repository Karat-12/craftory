import Link from "next/link";
import { ArrowUpRight } from "lucide-react";

export const metadata = { title: "Our story | Crafttory" };

export default function AboutPage() {
  return <section className="page-wrap story-page">
    <div className="page-intro"><span className="eyebrow">A little about us</span><h1>Giving, with a<br /><em>little more feeling.</em></h1><p>Crafttory is for the moments that deserve a little thought. The first hello, the big milestone, the small kindness you want someone to remember.</p></div>
    <div className="about-composition"><div className="about-photo" role="img" aria-label="A carefully wrapped gift with delicate details" /><div className="about-quote"><span>“</span><p>The best gifts feel like they could only have come from you.</p><small>That’s the feeling we’re after.</small></div></div>
    <div className="about-copy"><div><span className="eyebrow">Our point of view</span><h2>Thoughtfulness<br />is in the <em>details.</em></h2></div><div><p>We bring together beautiful things, carefully chosen details and the feeling you want to send. Every edit is an invitation to make your own, with space for a note, a favourite colour or a small something that says, “I know you.”</p><p>We’re a small gifting studio, and every enquiry is met by a real person who’ll help make the moment feel right. No checkout rush. No one-size-fits-all. Just a little care, from us to you.</p><Link className="text-link" href="/contact">Tell us what you have in mind <ArrowUpRight size={16} /></Link></div></div>
  </section>;
}
