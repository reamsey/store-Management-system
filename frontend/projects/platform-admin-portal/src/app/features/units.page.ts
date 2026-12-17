import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { GatewayApiClient, UnitDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { ToastService } from 'ui';

@Component({
  selector: 'app-units-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  template: `
    <div class="adm-page">
      <div style="display:flex;justify-content:space-between;align-items:center">
        <h2>{{ 'nav.units' | t }}</h2>
        <button type="button" class="adm-btn" (click)="load()">{{ 'common.refresh' | t }}</button>
      </div>

      <form class="adm-card" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:0.75rem;align-items:end" (ngSubmit)="save()">
        <div>
          <label style="display:block;font-size:0.8rem;margin-bottom:0.2rem">Code</label>
          <input name="code" [(ngModel)]="code" required placeholder="CAN" style="width:100%;padding:0.45rem" />
        </div>
        <div>
          <label style="display:block;font-size:0.8rem;margin-bottom:0.2rem">Name (EN)</label>
          <input name="nameEn" [(ngModel)]="nameEn" required placeholder="Can" style="width:100%;padding:0.45rem" />
        </div>
        <div>
          <label style="display:block;font-size:0.8rem;margin-bottom:0.2rem">Name (KM)</label>
          <input name="nameKm" [(ngModel)]="nameKm" required placeholder="កំប៉ុង" style="width:100%;padding:0.45rem" />
        </div>
        <div>
          <label style="display:block;font-size:0.8rem;margin-bottom:0.2rem">Base Unit Code</label>
          <input name="baseUnitCode" [(ngModel)]="baseUnitCode" placeholder="PCS" style="width:100%;padding:0.45rem" />
        </div>
        <div>
          <label style="display:block;font-size:0.8rem;margin-bottom:0.2rem">Conversion Factor</label>
          <input name="conversionToBase" type="number" step="0.001" [(ngModel)]="conversionToBase" required style="width:100%;padding:0.45rem" />
        </div>
        <div style="display:flex;gap:0.4rem">
          <button type="submit" class="adm-btn adm-btn-primary">
            {{ editingUnit() ? ('common.save' | t) : ('common.create' | t) }}
          </button>
          @if (editingUnit()) {
            <button type="button" class="adm-btn" (click)="reset()">{{ 'common.cancel' | t }}</button>
          }
        </div>
      </form>

      <div class="adm-card">
        <table style="width:100%;border-collapse:collapse">
          <thead>
            <tr>
              <th style="text-align:left;padding:0.5rem">Code</th>
              <th style="text-align:left;padding:0.5rem">Name (EN)</th>
              <th style="text-align:left;padding:0.5rem">Name (KM)</th>
              <th style="text-align:left;padding:0.5rem">Base Unit</th>
              <th style="text-align:left;padding:0.5rem">Factor</th>
              <th style="text-align:left;padding:0.5rem">{{ 'common.actions' | t }}</th>
            </tr>
          </thead>
          <tbody>
            @for (u of units(); track u.id) {
              <tr style="border-top:1px solid #f1f5f9">
                <td style="padding:0.65rem"><strong>{{ u.code }}</strong></td>
                <td style="padding:0.65rem">{{ u.nameEn }}</td>
                <td style="padding:0.65rem">{{ u.nameKm }}</td>
                <td style="padding:0.65rem">{{ u.baseUnitCode || '-' }}</td>
                <td style="padding:0.65rem">{{ u.conversionToBase }}</td>
                <td style="padding:0.65rem;display:flex;gap:0.4rem">
                  <button type="button" class="adm-btn" (click)="edit(u)">{{ 'common.edit' | t }}</button>
                  <button type="button" class="adm-btn adm-btn-danger" (click)="remove(u)">{{ 'common.delete' | t }}</button>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class UnitsPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);

  readonly units = signal<UnitDto[]>([]);
  readonly editingUnit = signal<UnitDto | null>(null);

  code = '';
  nameEn = '';
  nameKm = '';
  baseUnitCode = '';
  conversionToBase = 1;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.listUnits(false).subscribe({
      next: (res) => this.units.set(res),
      error: () => this.toast.showError('Failed to load units'),
    });
  }

  edit(u: UnitDto): void {
    this.editingUnit.set(u);
    this.code = u.code;
    this.nameEn = u.nameEn;
    this.nameKm = u.nameKm;
    this.baseUnitCode = u.baseUnitCode ?? '';
    this.conversionToBase = u.conversionToBase;
  }

  reset(): void {
    this.editingUnit.set(null);
    this.code = '';
    this.nameEn = '';
    this.nameKm = '';
    this.baseUnitCode = '';
    this.conversionToBase = 1;
  }

  save(): void {
    if (!this.code.trim() || !this.nameEn.trim() || !this.nameKm.trim()) return;
    const payload = {
      code: this.code.trim().toUpperCase(),
      nameEn: this.nameEn.trim(),
      nameKm: this.nameKm.trim(),
      baseUnitCode: this.baseUnitCode.trim().toUpperCase() || undefined,
      conversionToBase: Number(this.conversionToBase || 1),
      active: true,
    };
    const editing = this.editingUnit();
    const call$ = editing ? this.api.updateUnit(editing.id, payload) : this.api.createUnit(payload);
    call$.subscribe({
      next: () => {
        this.toast.showSuccess(editing ? 'Unit updated' : 'Unit created');
        this.reset();
        this.load();
      },
      error: () => this.toast.showError('Failed to save unit'),
    });
  }

  remove(u: UnitDto): void {
    this.api.deleteUnit(u.id).subscribe({
      next: () => {
        this.toast.showWarning(`Deleted unit ${u.code}`);
        if (this.editingUnit()?.id === u.id) {
          this.reset();
        }
        this.load();
      },
      error: () => this.toast.showError('Failed to delete unit'),
    });
  }
}
