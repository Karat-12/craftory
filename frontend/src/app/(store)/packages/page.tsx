import { CatalogGrid } from "@/components/catalog";

export const metadata = { title: "Gift edits | Crafttory" };

export default function PackagesPage() {
  return <section className="page-wrap">
    <div className="page-intro"><span className="eyebrow">Considered combinations</span><h1>Gift <em>edits.</em></h1><p>Little worlds of lovely, put together with care. Choose the feeling; we’ll take care of the details.</p></div>
    <CatalogGrid kind="packages" />
  </section>;
}
