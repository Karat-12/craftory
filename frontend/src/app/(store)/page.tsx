import Link from "next/link";
import { ArrowDown, ArrowUpRight, Sparkles } from "lucide-react";
import { CatalogGrid } from "@/components/catalog";
import { Reveal } from "@/components/motion";

export default function Home() {
  return <>
    <section className="hero">
      <div className="hero-copy">
        <span className="eyebrow hero-kicker"><Sparkles size={14} /> Thoughtfully made, joyfully given</span>
        <h1>Make a moment<br />of <em>being remembered.</em></h1>
        <p>Gifts that feel like you thought of everything. Carefully gathered, wrapped with intention, and made to mean a little more.</p>
        <div className="hero-cta"><Link className="button button-dark" href="/packages">Find your gift <ArrowUpRight size={17} /></Link><Link className="quiet-link" href="/about">A note about us</Link></div>
        <span className="hero-footnote"><ArrowDown size={14} /> A good place to begin</span>
      </div>
      <div className="hero-art" role="img" aria-label="A softly wrapped gift on a warm, sunlit table">
        <div className="hero-art-note"><span>made with</span><strong>intention</strong><i>and a little ribbon</i></div>
        <div className="art-stamp">C<br /><small>✳</small></div>
        <span className="hero-caption">A little lovely, just for you.</span>
      </div>
    </section>
    <div className="benefit-ribbon"><span>THE ART OF GIVING</span><i>✳</i><span>MADE PERSONAL</span><i>✳</i><span>WRAPPED WITH CARE</span><i>✳</i><span>ALWAYS THOUGHTFUL</span></div>
    <section className="intro-band">
      <Reveal><span className="eyebrow">A gift is a feeling, first</span><p>We believe the best gifts don’t just arrive. <em>They say something.</em></p><Link className="text-link" href="/about">The Crafttory story <ArrowUpRight size={16} /></Link></Reveal>
      <div className="intro-aside">For the birthdays, the thank-yous, the just-because.<br /><span>And all the little moments in between.</span></div>
    </section>
    <CatalogGrid kind="packages" limit={3} title="A thoughtful place to start." intro="Beautifully considered gift edits, ready to make someone’s day." />
    <section className="story-strip">
      <div className="story-photo" role="img" aria-label="Flowers arranged beside a handwritten note" />
      <Reveal className="story-text"><span className="eyebrow">Not just a thing. A feeling.</span><h2>It’s the little<br /><em>details</em> that stay.</h2><p>A ribbon tied just so. A note that sounds like you. A small surprise nestled beside the thing they came for. We bring the lovely details together, so all you have to do is give.</p><Link className="button button-outline" href="/collections">Explore the collection <ArrowUpRight size={16} /></Link></Reveal>
    </section>
    <section className="closing-cta"><span className="eyebrow">Your next lovely moment</span><h2>Someone came to mind,<br /><em>didn’t they?</em></h2><Link className="button button-dark" href="/collections">Let’s find their gift <ArrowUpRight size={17} /></Link><span className="closing-flower">✳</span></section>
  </>;
}