import { HttpClient } from '@angular/common/http';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { API_GATEWAY_URL } from 'api-client';

const mediaBlobCache = new Map<string, string>();
const PALETTE = ['#0f766e', '#0369a1', '#4338ca', '#b45309', '#be123c', '#15803d'];

@Component({
  selector: 'sa-product-image',
  standalone: true,
  template: `
    <div
      class="sa-prod-img"
      [style.width.px]="size()"
      [style.height.px]="size()"
      [style.background]="badgeColor()">
      @if (resolvedUrl(); as src) {
        <img [src]="src" [alt]="name()" (error)="onImageError()" />
      } @else {
        <svg viewBox="0 0 64 64" width="100%" height="100%" aria-hidden="true">
          <rect width="64" height="64" rx="12" [attr.fill]="badgeColor()" />
          <path d="M18 24h28l-3 22H21L18 24zm6-4a8 8 0 0 1 16 0" fill="none" stroke="rgba(255,255,255,0.45)" stroke-width="3" stroke-linecap="round" />
          <text
            x="32"
            y="40"
            text-anchor="middle"
            fill="#ffffff"
            font-family="system-ui, sans-serif"
            font-size="16"
            font-weight="700">
            {{ initials() }}
          </text>
        </svg>
      }
    </div>
  `,
  styles: [
    `
      .sa-prod-img {
        border-radius: 0.55rem;
        overflow: hidden;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;
        border: 1px solid #e2e8f0;
      }
      .sa-prod-img img {
        width: 100%;
        height: 100%;
        object-fit: cover;
        display: block;
      }
    `,
  ],
})
export class ProductImageComponent {
  private readonly http = inject(HttpClient, { optional: true });
  private readonly gatewayUrl = inject(API_GATEWAY_URL, { optional: true }) ?? 'http://localhost:8080';

  readonly mediaId = input<string | undefined | null>(undefined);
  readonly previewUrl = input<string | undefined | null>(undefined);
  readonly name = input<string>('Item');
  readonly size = input<number>(64);

  private readonly loadedUrl = signal<string | null>(null);
  private readonly loadFailed = signal(false);

  readonly resolvedUrl = computed(() => {
    const preview = this.previewUrl();
    if (preview) {
      return preview;
    }
    if (this.loadFailed()) {
      return null;
    }
    return this.loadedUrl();
  });

  readonly initials = computed(() => {
    const words = (this.name() || 'IT').trim().split(/\s+/).filter(Boolean);
    if (words.length === 0) return 'IT';
    if (words.length === 1) return words[0].slice(0, 2).toUpperCase();
    return (words[0][0] + words[1][0]).toUpperCase();
  });

  readonly badgeColor = computed(() => {
    const text = this.name() || 'Item';
    let hash = 0;
    for (let i = 0; i < text.length; i += 1) {
      hash = (hash * 31 + text.charCodeAt(i)) >>> 0;
    }
    return PALETTE[hash % PALETTE.length];
  });

  constructor() {
    effect(() => {
      const id = this.mediaId();
      const preview = this.previewUrl();
      this.loadFailed.set(false);
      if (preview || !id) {
        this.loadedUrl.set(null);
        return;
      }
      const cached = mediaBlobCache.get(id);
      if (cached) {
        this.loadedUrl.set(cached);
        return;
      }
      if (!this.http) {
        this.loadedUrl.set(null);
        return;
      }
      const url = `${this.gatewayUrl}/api/media/v1/media/${id}/content?thumbnail=true`;
      this.http.get(url, { responseType: 'blob' }).subscribe({
        next: (blob) => {
          if (typeof URL !== 'undefined' && typeof URL.createObjectURL === 'function') {
            const objectUrl = URL.createObjectURL(blob);
            mediaBlobCache.set(id, objectUrl);
            if (this.mediaId() === id) {
              this.loadedUrl.set(objectUrl);
            }
          }
        },
        error: () => {
          if (this.mediaId() === id) {
            this.loadFailed.set(true);
            this.loadedUrl.set(null);
          }
        },
      });
    });
  }

  onImageError(): void {
    this.loadFailed.set(true);
  }
}
