import { describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { GatewayApiClient } from './gateway-api.client';

describe('GatewayApiClient', () => {
  it('routes requests exclusively through API Gateway at http://localhost:8080/api/...', () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const client = TestBed.inject(GatewayApiClient);
    const httpMock = TestBed.inject(HttpTestingController);

    client.listProducts({ page: 0, size: 10 }).subscribe((res) => {
      expect(res.content).toHaveLength(0);
    });

    const req = httpMock.expectOne('http://localhost:8080/api/product-service/v1/products?page=0&size=10');
    expect(req.request.method).toBe('GET');
    req.flush({
      success: true,
      data: { content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 },
      timestamp: '2026-12-10T00:00:00Z',
    });
    httpMock.verify();
  });
});
