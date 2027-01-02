import Image from "next/image";
import Link from "next/link";
import { ArrowUpRight } from "lucide-react";

export const metadata = { title: "Our story" };

const approach = [
  ["01", "Understand the person and occasion", "Start with who the gift is for, what you’re celebrating and how you want them to feel."],
  ["02", "Choose thoughtful gifts", "Explore individual gifts or tell us what the recipient enjoys and what you have in mind."],
  ["03", "Bring the details together", "Consider the combination, your budget and any delivery preferences."],
  ["04", "Make it personal", "Add a message, a favourite detail or a personalisation request where available."],
  ["05", "Create a moment to remember", "The aim is a gift that feels considered before it is even unwrapped."],
];

export default function AboutPage() {
  return <section className="page-wrap story-page">
    <div className="story-opening">
      <div className="story-opening-copy">
        <span className="eyebrow">A gifting studio with feeling</span>
        <h1>Thoughtfully considered.<br /><em>Lovingly put together.</em></h1>
        <p>Crafttory is about more than what’s inside the box. It’s about the person you chose it for, the moment you want to make, and the care that goes into bringing it all together.</p>
        <Link className="text-link" href="/packages">Discover gift hampers <ArrowUpRight size={16} /></Link>
      </div>
      <figure className="story-opening-image">
        <Image src="https://images.unsplash.com/photo-1513201099705-a9746e1e201f?auto=format&fit=crop&w=1400&q=85" alt="A neatly wrapped gift shown as gifting inspiration" fill sizes="(max-width: 700px) 100vw, 55vw" priority unoptimized />
        <figcaption>A little thought, in every detail</figcaption>
      </figure>
    </div>

    <div className="story-why">
      <span className="eyebrow">Why Crafttory</span>
      <h2>A gift can say<br /><em>what words can’t.</em></h2>
      <p>Choosing something with another person in mind is its own kind of connection. We believe the most meaningful gifts feel considered: shaped by the occasion, the recipient and the little details that make it personal.</p>
    </div>

    <div className="about-process">
      <div className="about-process-title"><span className="eyebrow">The Crafttory approach</span><h2>From first thought<br /><em>to thoughtful gift.</em></h2></div>
      <ol>{approach.map(([number, title, description]) => <li key={number}><span>{number}</span><div><h3>{title}</h3><p>{description}</p></div></li>)}</ol>
    </div>

    <div className="story-details">
      <div className="story-details-heading"><span className="eyebrow">The details that matter</span><h2>It’s the finishing touches<br /><em>that feel like you.</em></h2></div>
      <div className="story-details-gallery">
        <figure><Image src="https://images.unsplash.com/photo-1549465220-1a8b9238cd48?auto=format&fit=crop&w=900&q=85" alt="Gift-wrapping inspiration with a neatly tied ribbon" fill sizes="(max-width: 700px) 100vw, 33vw" unoptimized /><figcaption>Wrapping worth keeping</figcaption></figure>
        <figure><Image src="https://images.unsplash.com/photo-1490750967868-88aa4486c946?auto=format&fit=crop&w=900&q=85" alt="Flowers as inspiration for a thoughtful gift arrangement" fill sizes="(max-width: 700px) 100vw, 33vw" unoptimized /><figcaption>A little something extra</figcaption></figure>
        <figure><Image src="https://images.unsplash.com/photo-1513201099705-a9746e1e201f?auto=format&fit=crop&w=900&q=85" alt="A handwritten card as inspiration for a personal note" fill sizes="(max-width: 700px) 100vw, 33vw" unoptimized /><figcaption>A note in your words</figcaption></figure>
      </div>
    </div>

    <div className="story-closing">
      <span className="eyebrow">Start with someone special</span>
      <h2>Let’s make the moment <em>mean something.</em></h2>
      <p>Explore the configured gift hampers or tell us what you’re imagining for a personal arrangement.</p>
      <div><Link className="button button-dark" href="/packages">Explore gift hampers <ArrowUpRight size={16} /></Link><Link className="text-link" href="/enquiry">Plan custom gifting <ArrowUpRight size={16} /></Link></div>
    </div>
  </section>;
}
