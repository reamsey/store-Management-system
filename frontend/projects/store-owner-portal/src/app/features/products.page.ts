import { Component, ElementRef, OnInit, ViewChild, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { CategoryDto, GatewayApiClient, ProductDto, UnitDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { ProductImageComponent, ToastService } from 'ui';
import { escapeHtml, generateBarcodeSvgMarkup } from './barcode-svg';

@Component({
  selector: 'app-products-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe, ProductImageComponent],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <h2>{{ 'nav.products' | t }}</h2>
        <div style="display:flex;gap:0.5rem;flex-wrap:wrap">
          <select [(ngModel)]="filterCategoryId" (ngModelChange)="load(0)">
            <option value="">All Categories</option>
            @for (c of categories(); track c.id) {
              <option [value]="c.id">{{ c.name }}</option>
            }
          </select>
          <input [(ngModel)]="searchQuery" [placeholder]="'common.search' | t" (keyup.enter)="load(0)" />
          <button type="button" class="sa-btn" (click)="load(0)">{{ 'common.search' | t }}</button>
        </div>
      </div>

      <form class="sa-card sa-form-grid" (ngSubmit)="save()">
        <div class="sa-field">
          <label>Category</label>
          <select name="categoryId" [(ngModel)]="categoryId">
            <option value="">Auto-create "General"</option>
            @for (c of categories(); track c.id) {
              <option [value]="c.id">{{ c.name }}</option>
            }
          </select>
        </div>
        <div class="sa-field">
          <label>Unit</label>
          <select name="unitId" [(ngModel)]="unitId">
            <option value="">Select Unit...</option>
            @for (u of units(); track u.id) {
              <option [value]="u.id">{{ u.nameEn }} ({{ u.nameKm }}) — {{ u.code }}</option>
            }
          </select>
        </div>
        <div class="sa-field">
          <label>SKU</label>
          <input name="sku" [(ngModel)]="sku" required placeholder="SKU-001" />
        </div>
        <div class="sa-field">
          <label>Name (EN)</label>
          <input name="name" [(ngModel)]="name" required placeholder="Jasmine Tea" />
        </div>
        <div class="sa-field">
          <label>Barcode</label>
          <input name="barcode" [(ngModel)]="barcode" placeholder="8850001001" />
        </div>
        <div class="sa-field">
          <label>Cost Price</label>
          <input name="costPrice" type="number" step="0.01" [(ngModel)]="costPrice" required />
        </div>
        <div class="sa-field">
          <label>Selling Price</label>
          <input name="sellingPrice" type="number" step="0.01" [(ngModel)]="sellingPrice" required />
        </div>
        <div class="sa-field">
          <label>Product Picture *</label>
          <div style="display:flex;align-items:center;gap:0.5rem">
            <sa-product-image
              [mediaId]="editingProduct()?.imageMediaId"
              [previewUrl]="picturePreviewUrl()"
              [name]="name || editingProduct()?.name || 'New'"
              [size]="42" />
            <input
              #pictureInput
              type="file"
              accept="image/png,image/jpeg,image/webp"
              (change)="onPictureSelected($event)" />
          </div>
        </div>
        <div style="display:flex;gap:0.5rem;align-items:end">
          <button type="submit" class="sa-btn sa-btn-primary" [disabled]="saving()">
            {{ editingProduct() ? ('common.save' | t) : ('common.create' | t) }}
          </button>
          @if (editingProduct()) {
            <button type="button" class="sa-btn" (click)="resetForm()">{{ 'common.cancel' | t }}</button>
          }
        </div>
      </form>

      <div class="sa-card">
        <div style="overflow-x:auto">
          <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
            <thead>
              <tr style="background:#f8fafc;color:#475569;text-align:left">
                <th style="padding:0.7rem">Picture</th>
                <th style="padding:0.7rem">SKU</th>
                <th style="padding:0.7rem">{{ 'nav.products' | t }}</th>
                <th style="padding:0.7rem">Category</th>
                <th style="padding:0.7rem">Unit</th>
                <th style="padding:0.7rem">Barcode</th>
                <th style="padding:0.7rem">Cost</th>
                <th style="padding:0.7rem">Price</th>
                <th style="padding:0.7rem">Currency</th>
                <th style="padding:0.7rem">{{ 'common.actions' | t }}</th>
              </tr>
            </thead>
            <tbody>
              @if (loading()) {
                <tr>
                  <td colspan="10" style="padding:1.25rem;text-align:center;color:#64748b">{{ 'common.loading' | t }}</td>
                </tr>
              } @else if (rows().length === 0) {
                <tr>
                  <td colspan="10" style="padding:1.25rem;text-align:center;color:#64748b">No records found.</td>
                </tr>
              } @else {
                @for (p of rows(); track p.id) {
                  <tr style="border-top:1px solid #f1f5f9">
                    <td style="padding:0.7rem">
                      <sa-product-image [mediaId]="p.imageMediaId" [name]="p.name" [size]="44" />
                    </td>
                    <td style="padding:0.7rem">{{ p.sku }}</td>
                    <td style="padding:0.7rem">{{ p.name }}</td>
                    <td style="padding:0.7rem">{{ getCategoryName(p.categoryId) }}</td>
                    <td style="padding:0.7rem">{{ getUnitName(p.unitId) }}</td>
                    <td style="padding:0.7rem">{{ p.barcode || '-' }}</td>
                    <td style="padding:0.7rem">{{ p.costPrice }}</td>
                    <td style="padding:0.7rem">{{ p.sellingPrice }}</td>
                    <td style="padding:0.7rem">{{ p.currency }}</td>
                    <td style="padding:0.7rem;display:flex;gap:0.4rem;flex-wrap:wrap">
                      <button type="button" class="sa-btn" (click)="openBarcodeModal(p)">Barcode</button>
                      <button type="button" class="sa-btn" (click)="startEdit(p)">{{ 'common.edit' | t }}</button>
                      <button type="button" class="sa-btn sa-btn-danger" (click)="remove(p)">{{ 'common.delete' | t }}</button>
                    </td>
                  </tr>
                }
              }
            </tbody>
          </table>
        </div>
        <div style="display:flex;justify-content:flex-end;gap:0.5rem;margin-top:0.75rem">
          <button type="button" class="sa-btn" [disabled]="page() <= 0" (click)="load(page() - 1)">Prev</button>
          <span style="align-self:center;font-size:0.85rem">{{ page() + 1 }} / {{ totalPages() }}</span>
          <button type="button" class="sa-btn" [disabled]="page() + 1 >= totalPages()" (click)="load(page() + 1)">Next</button>
        </div>
      </div>

      <div class="sa-card">
        <h3>Categories</h3>
        <form class="sa-form-grid" style="margin-bottom:0.85rem" (ngSubmit)="saveCategory()">
          <div class="sa-field">
            <label>Category Name</label>
            <input name="categoryName" [(ngModel)]="categoryName" required placeholder="Beverages" />
          </div>
          <div class="sa-field">
            <label>Slug (optional)</label>
            <input name="categorySlug" [(ngModel)]="categorySlug" placeholder="beverages" />
          </div>
          <div class="sa-field">
            <label>Description</label>
            <input name="categoryDescription" [(ngModel)]="categoryDescription" placeholder="Drinks & cold bottles" />
          </div>
          <div style="display:flex;gap:0.5rem;align-items:end">
            <button type="submit" class="sa-btn sa-btn-primary">
              {{ editingCategory() ? ('common.save' | t) : ('common.create' | t) }}
            </button>
            @if (editingCategory()) {
              <button type="button" class="sa-btn" (click)="resetCategoryForm()">{{ 'common.cancel' | t }}</button>
            }
          </div>
        </form>

        <div style="overflow-x:auto">
          <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
            <thead>
              <tr style="background:#f8fafc;color:#475569;text-align:left">
                <th style="padding:0.7rem">Name</th>
                <th style="padding:0.7rem">Slug</th>
                <th style="padding:0.7rem">Description</th>
                <th style="padding:0.7rem">{{ 'common.actions' | t }}</th>
              </tr>
            </thead>
            <tbody>
              @if (categories().length === 0) {
                <tr>
                  <td colspan="4" style="padding:1rem;text-align:center;color:#64748b">No categories yet.</td>
                </tr>
              } @else {
                @for (c of categories(); track c.id) {
                  <tr style="border-top:1px solid #f1f5f9">
                    <td style="padding:0.7rem">{{ c.name }}</td>
                    <td style="padding:0.7rem">{{ c.slug || c.code || '-' }}</td>
                    <td style="padding:0.7rem">{{ c.description || '-' }}</td>
                    <td style="padding:0.7rem;display:flex;gap:0.4rem">
                      <button type="button" class="sa-btn" (click)="startEditCategory(c)">{{ 'common.edit' | t }}</button>
                      <button type="button" class="sa-btn sa-btn-danger" (click)="removeCategory(c)">{{ 'common.delete' | t }}</button>
                    </td>
                  </tr>
                }
              }
            </tbody>
          </table>
        </div>
      </div>
      @if (barcodeProduct(); as bp) {
        <div
          style="position:fixed;inset:0;background:rgba(15,23,42,0.55);display:flex;align-items:center;justify-content:center;padding:1rem;z-index:1000"
          (click)="barcodeProduct.set(null)">
          <div
            class="sa-card"
            style="width:100%;max-width:460px;background:#fff;box-shadow:0 20px 50px rgba(0,0,0,0.2)"
            (click)="$event.stopPropagation()">
            <h3 style="margin-top:0">Print Barcode Sticker</h3>
            <p style="margin-top:0;color:#64748b;font-size:0.88rem">
              Product: <strong>{{ bp.name }}</strong>
            </p>

            <div class="sa-form-grid" style="margin-bottom:0.85rem">
              <div class="sa-field">
                <label>Barcode Value (Code 128)</label>
                <input name="barcodePrintValue" [(ngModel)]="barcodePrintValue" placeholder="8850001001" />
              </div>
              <div class="sa-field">
                <label>Copies (Stickers)</label>
                <input name="barcodeCopies" type="number" min="1" max="200" step="1" [(ngModel)]="barcodeCopies" />
              </div>
              <div class="sa-field">
                <label>Sticker Size</label>
                <select name="barcodeSize" [(ngModel)]="barcodeSize">
                  <option value="50x30">50 × 30 mm (Standard)</option>
                  <option value="40x25">40 × 25 mm (Small)</option>
                  <option value="60x40">60 × 40 mm (Large)</option>
                </select>
              </div>
              <div class="sa-field" style="display:flex;flex-direction:column;justify-content:center;gap:0.35rem">
                <label style="display:flex;align-items:center;gap:0.4rem;font-weight:500">
                  <input type="checkbox" name="showPrice" [(ngModel)]="barcodeShowPrice" />
                  Show Price
                </label>
                <label style="display:flex;align-items:center;gap:0.4rem;font-weight:500">
                  <input type="checkbox" name="showSku" [(ngModel)]="barcodeShowSku" />
                  Show SKU
                </label>
              </div>
            </div>

            <div style="border:1px dashed #94a3b8;border-radius:8px;padding:0.75rem;text-align:center;background:#fff;margin-bottom:1rem">
              <div style="font-size:0.75rem;color:#64748b;margin-bottom:0.35rem">Sticker Preview</div>
              <div style="max-width:240px;margin:0 auto;border:1px solid #e2e8f0;padding:0.5rem;border-radius:4px">
                <div style="font-weight:700;font-size:0.86rem;margin-bottom:0.2rem;color:#0f172a">{{ bp.name }}</div>
                <div [innerHTML]="previewBarcodeSvg()"></div>
                <div style="font-family:monospace;font-size:0.8rem;letter-spacing:0.08em;margin-top:0.2rem;color:#0f172a">
                  {{ barcodePrintValue || bp.barcode || bp.sku }}
                </div>
                <div style="display:flex;justify-content:center;gap:0.5rem;font-size:0.78rem;margin-top:0.15rem;color:#334155">
                  @if (barcodeShowSku) {
                    <span>{{ bp.sku }}</span>
                  }
                  @if (barcodeShowPrice) {
                    <strong>{{ bp.currency === 'KHR' ? '៛' : '$' }}{{ bp.sellingPrice }}</strong>
                  }
                </div>
              </div>
            </div>

            <div style="display:flex;justify-content:flex-end;gap:0.5rem">
              <button type="button" class="sa-btn" (click)="barcodeProduct.set(null)">{{ 'common.cancel' | t }}</button>
              <button type="button" class="sa-btn sa-btn-primary" (click)="printBarcodeStickers()">
                Print {{ barcodeCopies }} Sticker{{ barcodeCopies === 1 ? '' : 's' }}
              </button>
            </div>
          </div>
        </div>
      }
    </div>
  `,
})
export class ProductsPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);
  private readonly sanitizer = inject(DomSanitizer);

  @ViewChild('pictureInput') pictureInput?: ElementRef<HTMLInputElement>;

  readonly rows = signal<ProductDto[]>([]);
  readonly categories = signal<CategoryDto[]>([]);
  readonly units = signal<UnitDto[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly page = signal(0);
  readonly totalPages = signal(1);
  readonly editingProduct = signal<ProductDto | null>(null);
  readonly editingCategory = signal<CategoryDto | null>(null);
  readonly barcodeProduct = signal<ProductDto | null>(null);
  readonly selectedPictureFile = signal<File | null>(null);
  readonly picturePreviewUrl = signal<string | null>(null);

  barcodePrintValue = '';
  barcodeCopies = 1;
  barcodeSize: '50x30' | '40x25' | '60x40' = '50x30';
  barcodeShowPrice = true;
  barcodeShowSku = true;

  searchQuery = '';
  filterCategoryId = '';
  categoryId = '';
  unitId = '';
  sku = '';
  name = '';
  barcode = '';
  costPrice = 2;
  sellingPrice = 4.5;
  categoryName = '';
  categorySlug = '';
  categoryDescription = '';

  ngOnInit(): void {
    this.loadCategories();
    this.loadUnits();
    this.load(0);
  }

  loadUnits(): void {
    this.api.listUnits(true).subscribe({
      next: (res) => {
        this.units.set(res);
        if (res.length && !this.unitId) {
          const preferred = res.find((u) => u.code === 'PCS') ?? res[0];
          this.unitId = preferred.id;
        }
      },
      error: () => {},
    });
  }

  loadCategories(): void {
    this.api.listCategories().subscribe({
      next: (res) => {
        this.categories.set(res.content);
        if (res.content.length && !this.categoryId) {
          this.categoryId = res.content[0].id;
        }
      },
      error: () => {},
    });
  }

  load(p: number): void {
    this.loading.set(true);
    this.api
      .listProducts({
        page: p,
        size: 15,
        q: this.searchQuery || undefined,
        categoryId: this.filterCategoryId || undefined,
      })
      .subscribe({
        next: (res) => {
          this.rows.set(res.content);
          this.page.set(res.page);
          this.totalPages.set(res.totalPages || 1);
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
  }

  getCategoryName(catId?: string): string {
    if (!catId) return '-';
    return this.categories().find((c) => c.id === catId)?.name ?? '-';
  }

  getUnitName(uId?: string): string {
    if (!uId) return '-';
    const unit = this.units().find((u) => u.id === uId);
    return unit ? `${unit.nameEn} (${unit.nameKm})` : '-';
  }

  onPictureSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.selectedPictureFile.set(file);
    const prev = this.picturePreviewUrl();
    if (prev && typeof URL !== 'undefined') {
      URL.revokeObjectURL(prev);
    }
    if (file && typeof URL !== 'undefined' && typeof URL.createObjectURL === 'function') {
      this.picturePreviewUrl.set(URL.createObjectURL(file));
    } else {
      this.picturePreviewUrl.set(null);
    }
  }

  openBarcodeModal(product: ProductDto): void {
    this.barcodeProduct.set(product);
    this.barcodePrintValue = (product.barcode || product.sku || '').trim();
    this.barcodeCopies = 1;
    this.barcodeSize = '50x30';
    this.barcodeShowPrice = true;
    this.barcodeShowSku = true;
  }

  previewBarcodeSvg(): SafeHtml {
    const product = this.barcodeProduct();
    const code = (this.barcodePrintValue || product?.barcode || product?.sku || 'ITEM').trim();
    return this.sanitizer.bypassSecurityTrustHtml(generateBarcodeSvgMarkup(code, 42, 1.6));
  }

  printBarcodeStickers(): void {
    const product = this.barcodeProduct();
    if (!product || typeof window === 'undefined') return;
    const code = (this.barcodePrintValue || product.barcode || product.sku || 'ITEM').trim();
    const copies = Math.max(1, Math.min(200, Math.floor(Number(this.barcodeCopies) || 1)));
    const [wMm, hMm] = this.barcodeSize.split('x').map(Number);
    const barHeight = this.barcodeSize === '40x25' ? 30 : this.barcodeSize === '60x40' ? 52 : 38;
    const svg = generateBarcodeSvgMarkup(code, barHeight, 1.5);
    const metaParts: string[] = [];
    if (this.barcodeShowSku) metaParts.push(`<span>${escapeHtml(product.sku)}</span>`);
    if (this.barcodeShowPrice) {
      const symbol = product.currency === 'KHR' ? '៛' : '$';
      metaParts.push(`<strong>${symbol}${product.sellingPrice}</strong>`);
    }
    const labelHtml = `
      <div class="label">
        <div class="name">${escapeHtml(product.name)}</div>
        <div class="bars">${svg}</div>
        <div class="code">${escapeHtml(code)}</div>
        ${metaParts.length ? `<div class="meta">${metaParts.join(' · ')}</div>` : ''}
      </div>
    `;
    const sheet = Array.from({ length: copies }, () => labelHtml).join('');
    const win = window.open('', '_blank', 'width=720,height=640');
    if (!win) {
      this.toast.showWarning('Please allow pop-ups to print barcode stickers');
      return;
    }
    win.document.write(`<!doctype html>
<html>
<head>
  <meta charset="utf-8" />
  <title>Barcode Stickers - ${escapeHtml(product.name)}</title>
  <style>
    * { box-sizing: border-box; }
    body { margin: 0; padding: 8px; font-family: Arial, sans-serif; background: #fff; color: #000; }
    .grid { display: flex; flex-wrap: wrap; gap: 4mm; align-items: flex-start; }
    .label {
      width: ${wMm}mm;
      height: ${hMm}mm;
      border: 1px dashed #cbd5e1;
      padding: 1.8mm 2mm;
      display: flex;
      flex-direction: column;
      justify-content: center;
      align-items: center;
      text-align: center;
      page-break-inside: avoid;
      break-inside: avoid;
    }
    .name { font-size: ${hMm <= 25 ? '7.5pt' : '8.5pt'}; font-weight: 700; line-height: 1.1; margin-bottom: 1mm; max-width: 100%; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
    .bars { width: 100%; }
    .code { font-family: monospace; font-size: 7.5pt; letter-spacing: 0.08em; margin-top: 0.6mm; }
    .meta { font-size: 7.5pt; margin-top: 0.4mm; }
    @media print {
      body { padding: 0; }
      .label { border: none; }
    }
  </style>
</head>
<body>
  <div class="grid">${sheet}</div>
  <script>window.onload = function() { window.print(); };</script>
</body>
</html>`);
    win.document.close();
  }

  startEdit(product: ProductDto): void {
    this.editingProduct.set(product);
    this.categoryId = product.categoryId ?? this.categories()[0]?.id ?? '';
    this.unitId = product.unitId ?? this.units()[0]?.id ?? '';
    this.sku = product.sku === '-' ? '' : product.sku;
    this.name = product.name;
    this.barcode = product.barcode ?? '';
    this.costPrice = product.costPrice;
    this.sellingPrice = product.sellingPrice;
    this.selectedPictureFile.set(null);
    this.picturePreviewUrl.set(null);
    if (this.pictureInput) {
      this.pictureInput.nativeElement.value = '';
    }
  }

  resetForm(): void {
    this.editingProduct.set(null);
    const defaultUnit = this.units().find((u) => u.code === 'PCS') ?? this.units()[0];
    this.unitId = defaultUnit?.id ?? '';
    this.sku = '';
    this.name = '';
    this.barcode = '';
    this.costPrice = 2;
    this.sellingPrice = 4.5;
    this.selectedPictureFile.set(null);
    const prev = this.picturePreviewUrl();
    if (prev && typeof URL !== 'undefined') {
      URL.revokeObjectURL(prev);
    }
    this.picturePreviewUrl.set(null);
    if (this.pictureInput) {
      this.pictureInput.nativeElement.value = '';
    }
  }

  save(): void {
    if (!this.sku.trim() || !this.name.trim()) return;
    const editing = this.editingProduct();
    const pictureFile = this.selectedPictureFile();

    if (!editing && !pictureFile) {
      this.toast.showError('Product picture is required');
      return;
    }
    if (editing && !editing.imageMediaId && !pictureFile) {
      this.toast.showError('Product picture is required');
      return;
    }

    const withMediaId = (apply: (mediaId?: string) => void): void => {
      if (!pictureFile) {
        apply(editing?.imageMediaId);
        return;
      }
      this.saving.set(true);
      this.api.uploadMedia('PRODUCT', editing?.id, pictureFile, 'product-images').subscribe({
        next: (asset) => apply(asset.id),
        error: (err) => {
          this.saving.set(false);
          this.toast.showError(this.extractError(err, 'Failed to upload product picture'));
        },
      });
    };

    if (editing) {
      const catId = this.categoryId || editing.categoryId || this.categories()[0]?.id;
      if (!catId) {
        this.toast.showError('Select a category first');
        return;
      }
      withMediaId((mediaId) => {
        this.saving.set(true);
        this.api
          .updateCatalogProduct({
            id: editing.id,
            name: this.name.trim(),
            categoryId: catId,
            unitId: this.unitId || undefined,
            variantId: editing.variantId,
            sku: this.sku.trim(),
            barcodeId: editing.barcodeId,
            barcode: this.barcode.trim() || undefined,
            priceId: editing.priceId,
            costPrice: Number(this.costPrice),
            sellingPrice: Number(this.sellingPrice),
            currency: editing.currency ?? 'USD',
            primaryImageMediaId: mediaId,
          })
          .subscribe({
            next: () => {
              this.saving.set(false);
              this.toast.showSuccess('Product updated');
              this.resetForm();
              this.load(this.page());
            },
            error: (err) => {
              this.saving.set(false);
              this.toast.showError(this.extractError(err, 'Failed to update product'));
            },
          });
      });
      return;
    }

    const submitWithCategory = (catId: string): void => {
      withMediaId((mediaId) => {
        this.saving.set(true);
        this.api
          .createCatalogProduct({
            categoryId: catId,
            unitId: this.unitId || undefined,
            sku: this.sku.trim(),
            name: this.name.trim(),
            barcode: this.barcode.trim() || undefined,
            costPrice: Number(this.costPrice),
            sellingPrice: Number(this.sellingPrice),
            currency: 'USD',
            primaryImageMediaId: mediaId,
          })
          .subscribe({
            next: () => {
              this.saving.set(false);
              this.toast.showSuccess('Product created with picture, variant, and price');
              this.resetForm();
              this.load(0);
            },
            error: (err) => {
              this.saving.set(false);
              this.toast.showError(this.extractError(err, 'Failed to create product'));
            },
          });
      });
    };

    if (this.categoryId) {
      submitWithCategory(this.categoryId);
      return;
    }

    this.api.createCategory('General', `general-${Date.now()}`).subscribe({
      next: (cat) => {
        this.categories.update((list) => [cat, ...list]);
        this.categoryId = cat.id;
        submitWithCategory(cat.id);
      },
      error: () => {
        this.saving.set(false);
        this.toast.showError('Failed to create default category');
      },
    });
  }

  remove(product: ProductDto): void {
    this.api.deleteProduct(product.id).subscribe({
      next: () => {
        this.toast.showWarning(`Deleted ${product.name}`);
        if (this.editingProduct()?.id === product.id) {
          this.resetForm();
        }
        this.load(this.page());
      },
      error: (err) => this.toast.showError(this.extractError(err, 'Failed to delete product')),
    });
  }

  private extractError(err: unknown, fallback: string): string {
    const httpErr = err as { error?: { detail?: string; title?: string; message?: string } };
    return httpErr?.error?.detail || httpErr?.error?.title || httpErr?.error?.message || fallback;
  }

  startEditCategory(cat: CategoryDto): void {
    this.editingCategory.set(cat);
    this.categoryName = cat.name;
    this.categorySlug = cat.slug ?? cat.code ?? '';
    this.categoryDescription = cat.description ?? '';
  }

  resetCategoryForm(): void {
    this.editingCategory.set(null);
    this.categoryName = '';
    this.categorySlug = '';
    this.categoryDescription = '';
  }

  saveCategory(): void {
    if (!this.categoryName.trim()) {
      return;
    }
    const editing = this.editingCategory();
    if (editing) {
      this.api
        .updateCategory(editing.id, {
          name: this.categoryName.trim(),
          slug: this.categorySlug.trim() || undefined,
          description: this.categoryDescription.trim() || undefined,
          active: editing.active ?? true,
        })
        .subscribe({
          next: () => {
            this.toast.showSuccess('Category updated');
            this.resetCategoryForm();
            this.loadCategories();
          },
          error: (err) => this.toast.showError(this.extractError(err, 'Failed to update category')),
        });
      return;
    }

    this.api
      .createCategory(
        this.categoryName.trim(),
        this.categorySlug.trim() || undefined,
        this.categoryDescription.trim() || undefined,
      )
      .subscribe({
        next: (created) => {
          this.toast.showSuccess('Category created');
          this.categoryId = created.id;
          this.resetCategoryForm();
          this.loadCategories();
        },
        error: (err) => this.toast.showError(this.extractError(err, 'Failed to create category')),
      });
  }

  removeCategory(cat: CategoryDto): void {
    this.api.deleteCategory(cat.id).subscribe({
      next: () => {
        this.toast.showWarning(`Deleted category ${cat.name}`);
        if (this.editingCategory()?.id === cat.id) {
          this.resetCategoryForm();
        }
        if (this.categoryId === cat.id) {
          this.categoryId = '';
        }
        this.loadCategories();
      },
      error: (err) => this.toast.showError(this.extractError(err, 'Failed to delete category')),
    });
  }
}
