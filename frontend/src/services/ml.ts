import { apiRequest } from './api';

import type {
  MlProduct,
  MlModelSnapshot,
  OptimalPriceResponse,
  WhatIfResponse,
  ElasticityResponse,
} from '../types/ml';

export const mlApi = {
  getModel(product: MlProduct): Promise<MlModelSnapshot> {
    return apiRequest<MlModelSnapshot>(
      `/api/ml/model?product=${encodeURIComponent(product)}`
    );
  },

  getOptimalPrice(
    product: MlProduct
  ): Promise<OptimalPriceResponse> {
    return apiRequest<OptimalPriceResponse>(
      '/api/ml/optimal-price',
      {
        method: 'POST',
        body: JSON.stringify({ product }),
      }
    );
  },

  getElasticity(
    product: MlProduct
  ): Promise<ElasticityResponse> {
    return apiRequest<ElasticityResponse>(
      '/api/ml/elasticity',
      {
        method: 'POST',
        body: JSON.stringify({ product }),
      }
    );
  },

  getWhatIf(
    product: MlProduct,
    newPrice: number
  ): Promise<WhatIfResponse> {
    return apiRequest<WhatIfResponse>(
      '/api/ml/what-if',
      {
        method: 'POST',
        body: JSON.stringify({
          product,
          newPrice,
        }),
      }
    );
  },
};
