import { apiRequest } from './api';

import type {
  RevenueAssuranceSummary,
  ExceptionReport,
  ExceptionStatus,
  ReconciliationSummary,
  RevenueAssuranceKpis,
} from '../types/revenueAssurance';

export const dashboardApi = {
  getSummary(): Promise<RevenueAssuranceSummary> {
    return apiRequest<RevenueAssuranceSummary>(
      '/api/ra/reports/summary'
    );
  },

  getExceptions(
    status?: ExceptionStatus,
    product?: string
  ): Promise<ExceptionReport> {
    const params = new URLSearchParams();

    if (status) {
      params.set('status', status);
    }

    if (product) {
      params.set('product', product);
    }

    const query = params.toString();

    return apiRequest<ExceptionReport>(
      `/api/ra/reports/exceptions${query ? `?${query}` : ''}`
    );
  },

  getKpis(): Promise<RevenueAssuranceKpis> {
    return apiRequest<RevenueAssuranceKpis>(
      '/api/ra/reports/kpis'
    );
  },
  getReconciliation(): Promise<ReconciliationSummary> {
    return apiRequest<ReconciliationSummary>(
      '/api/recompute/summary'
    );
  },
};