import { Component, input, output } from '@angular/core';
import { TranslatePipe } from 'i18n';

export interface TableColumn<T> {
  key: string;
  labelKey: string;
  render?: (row: T) => string;
}

@Component({
  selector: 'sa-data-table',
  standalone: true,
  imports: [TranslatePipe],
  template: `
    <div class="sa-table-wrap">
      <table>
        <thead>
          <tr>
            @for (col of columns(); track col.key) {
              <th>{{ col.labelKey | t }}</th>
            }
          </tr>
        </thead>
        <tbody>
          @if (loading()) {
            <tr>
              <td [attr.colspan]="columns().length" class="sa-empty">{{ 'common.loading' | t }}</td>
            </tr>
          } @else if (rows().length === 0) {
            <tr>
              <td [attr.colspan]="columns().length" class="sa-empty">{{ 'common.empty' | t }}</td>
            </tr>
          } @else {
            @for (row of rows(); track $index) {
              <tr>
                @for (col of columns(); track col.key) {
                  <td>{{ cellValue(row, col) }}</td>
                }
              </tr>
            }
          }
        </tbody>
      </table>
      @if (totalPages() > 1) {
        <div class="sa-pager">
          <span>{{ 'common.page' | t }} {{ page() + 1 }} {{ 'common.of' | t }} {{ totalPages() }}</span>
          <div class="sa-pager-btns">
            <button type="button" [disabled]="page() <= 0" (click)="pageChange.emit(page() - 1)">
              {{ 'common.previous' | t }}
            </button>
            <button type="button" [disabled]="page() + 1 >= totalPages()" (click)="pageChange.emit(page() + 1)">
              {{ 'common.next' | t }}
            </button>
          </div>
        </div>
      }
    </div>
  `,
  styles: [
    `
      .sa-table-wrap {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 0.875rem;
        overflow: hidden;
      }
      table {
        width: 100%;
        border-collapse: collapse;
        font-size: 0.9rem;
      }
      th,
      td {
        padding: 0.75rem 1rem;
        text-align: left;
        border-bottom: 1px solid #f1f5f9;
      }
      th {
        background: #f8fafc;
        color: #475569;
        font-weight: 600;
        font-size: 0.8rem;
      }
      .sa-empty {
        text-align: center;
        color: #64748b;
        padding: 1.75rem;
      }
      .sa-pager {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding: 0.75rem 1rem;
        background: #f8fafc;
        font-size: 0.85rem;
      }
      .sa-pager-btns {
        display: flex;
        gap: 0.5rem;
      }
      button {
        padding: 0.35rem 0.75rem;
        border-radius: 0.5rem;
        border: 1px solid #cbd5e1;
        background: #ffffff;
        cursor: pointer;
      }
      button:disabled {
        opacity: 0.45;
        cursor: not-allowed;
      }
    `,
  ],
})
export class DataTableComponent<T extends object> {
  readonly columns = input.required<TableColumn<T>[]>();
  readonly rows = input.required<T[]>();
  readonly loading = input(false);
  readonly page = input(0);
  readonly totalPages = input(1);
  readonly pageChange = output<number>();

  cellValue(row: T, col: TableColumn<T>): string {
    if (col.render) {
      return col.render(row);
    }
    const val = (row as Record<string, unknown>)[col.key];
    return val === null || val === undefined ? '-' : String(val);
  }
}
