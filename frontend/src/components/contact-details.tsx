"use client";

import { ArrowUpRight, AtSign, Mail, Phone } from "lucide-react";
import { useEffect, useState } from "react";
import { ApiError, storeSettingsApi } from "@/lib/api";
import type { PublicStoreSettings } from "@/lib/contracts";

export function ContactDetails() {
  const [settings, setSettings] = useState<PublicStoreSettings | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      void storeSettingsApi.publicSettings()
        .then(setSettings)
        .catch((cause: unknown) => setError(cause instanceof ApiError
          ? cause.message
          : "Contact details couldn’t be loaded."))
        .finally(() => setLoading(false));
    }, 0);
    return () => window.clearTimeout(timer);
  }, []);

  return <div className="contact-card">
    <Mail />
    <span className="eyebrow">Send us a note</span>
    {loading ? <h2>Loading contact details…</h2> : settings ? <>
      <h2>{settings.contactEmail}</h2>
      <a className="text-link" href={`mailto:${settings.contactEmail}`}>Write an email <ArrowUpRight size={16} /></a>
      {settings.contactPhone && <a className="contact-detail-link" href={`tel:${settings.contactPhone}`}><Phone size={15} />{settings.contactPhone}</a>}
      {settings.instagramUrl && <a className="contact-detail-link" href={settings.instagramUrl} target="_blank" rel="noreferrer"><AtSign size={15} />Follow along on Instagram <ArrowUpRight size={14} /></a>}
    </> : <p role="alert">{error || "Contact details are temporarily unavailable."}</p>}
  </div>;
}
