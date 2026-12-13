import { describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { GatewayApiClient } from './gateway-api.client';

describe('GatewayApiClient', () => {
  it('routes requests exclusively through API Gateway and normalizes product variants', () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const client = TestBed.inject(GatewayApiClient);
    const httpMock = TestBed.inject(HttpTestingController);

    client.listProducts({ page: 0, size: 10 }).subscribe((res) => {
      expect(res.content).toHaveLength(1);
      expect(res.content[0].sku).toBe('SKU-1');
      expect(res.content[0].sellingPrice).toBe(5.5);
      expect(res.content[0].barcode).toBe('885001');
    });

    const req = httpMock.expectOne('http://localhost:8080/api/product-service/v1/products?page=0&size=10');
    expect(req.request.method).toBe('GET');
    req.flush({
      success: true,
      data: {
        content: [
          {
            id: 'prod-1',
            name: 'Iced Matcha',
            active: true,
            variants: [
              {
                id: 'var-1',
                sku: 'SKU-1',
                name: 'Iced Matcha',
                barcodes: [{ code: '885001', primaryBarcode: true }],
                prices: [{ sellingPrice: 5.5, costPrice: 2.5, currency: 'USD', active: true }],
              },
            ],
          },
        ],
        page: 0,
        size: 10,
        totalElements: 1,
        totalPages: 1,
      },
      timestamp: '2026-12-10T00:00:00Z',
    });
    httpMock.verify();
  });
});
