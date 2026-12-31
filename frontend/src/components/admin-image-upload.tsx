"use client";

import { ImagePlus, LoaderCircle, Upload } from "lucide-react";
import Image from "next/image";
import { useRef, useState } from "react";
import { getAdminToken } from "@/components/admin-ui";
import { adminApi, ApiError } from "@/lib/api";

const MAX_FILE_SIZE = 10 * 1024 * 1024;
const ACCEPTED_TYPES = ["image/jpeg", "image/png", "image/webp"];

type AdminImageUploadProps = {
  resource: "products" | "packages";
  imageUrl: string;
  imageAlt: string;
  onImageUrlChange: (imageUrl: string) => void;
};

export function AdminImageUpload({
  resource,
  imageUrl,
  imageAlt,
  onImageUrlChange,
}: AdminImageUploadProps) {
  const fileInput = useRef<HTMLInputElement>(null);
  const [uploading, setUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [error, setError] = useState("");
  const [uploaded, setUploaded] = useState(false);

  async function upload(file?: File) {
    setError("");
    setUploaded(false);
    if (!file) return;
    if (file.size > MAX_FILE_SIZE) {
      setError("Choose an image smaller than 10 MB.");
      return;
    }
    if (file.type && !ACCEPTED_TYPES.includes(file.type)) {
      setError("Choose a JPG, PNG or WebP image.");
      return;
    }
    const token = getAdminToken();
    if (!token) {
      setError("Your admin session has expired. Sign in again before uploading.");
      return;
    }

    setUploading(true);
    setProgress(0);
    try {
      const result = await adminApi.uploadImage(token, resource, file, setProgress);
      onImageUrlChange(result.secureUrl);
      setUploaded(true);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The image couldn’t be uploaded. Please try again.");
    } finally {
      setUploading(false);
    }
  }

  return (
    <section className="admin-image-upload" aria-label="Catalogue image">
      <div className="admin-image-upload-preview" aria-live="polite">
        {imageUrl ? (
          <Image
            src={imageUrl}
            alt={imageAlt || "Catalogue image preview"}
            fill
            sizes="(max-width: 600px) 100vw, 260px"
            unoptimized
          />
        ) : (
          <div className="admin-image-placeholder">
            <ImagePlus size={23} strokeWidth={1.4} />
            <span>Image preview</span>
          </div>
        )}
      </div>
      <div className="admin-image-upload-controls">
        <span className="eyebrow">A considered first impression</span>
        <p>Upload a JPG, PNG or WebP image, up to 10 MB.</p>
        <input
          ref={fileInput}
          className="admin-image-file-input"
          type="file"
          accept="image/jpeg,image/png,image/webp"
          aria-label={`Choose ${resource === "products" ? "product" : "package"} image`}
          disabled={uploading}
          onChange={(event) => {
            void upload(event.currentTarget.files?.[0]);
            event.currentTarget.value = "";
          }}
        />
        <button
          type="button"
          className="button button-outline admin-image-pick"
          disabled={uploading}
          onClick={() => fileInput.current?.click()}
        >
          {uploading ? <LoaderCircle className="admin-image-spinner" size={15} /> : <Upload size={15} />}
          {uploading ? `Uploading ${progress}%` : imageUrl ? "Choose another image" : "Choose an image"}
        </button>
        {uploading && (
          <progress className="admin-image-progress" max={100} value={progress} aria-label="Image upload progress">
            {progress}%
          </progress>
        )}
        {uploaded && <p className="admin-image-success" role="status">Image uploaded securely.</p>}
        {error && <p className="admin-image-error" role="alert">{error}</p>}
      </div>
      <label className="field-label admin-image-url">
        Image URL <span>Upload an image or paste an existing URL.</span>
        <input
          type="text"
          maxLength={2048}
          value={imageUrl}
          onChange={(event) => {
            setUploaded(false);
            onImageUrlChange(event.target.value);
          }}
          placeholder="https://… or /images/…"
        />
      </label>
    </section>
  );
}
