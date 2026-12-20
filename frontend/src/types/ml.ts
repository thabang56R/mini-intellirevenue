export type MlProduct =
  | 'PERSONAL_LOAN'
  | 'CREDIT_CARD'
  | 'SAVINGS';

export interface MlModelSnapshot {
  id: number;
  product: MlProduct;
  w0: number;
  w1: number;
  w2: number;
  w3: number;
  w4: number;
  accuracy: number;
  precision: number;
  recall: number;
  tp: number;
  tn: number;
  fp: number;
  fn: number;
  trainingCount: number;
  testCount: number;
  trainedAt: string;
}

export interface OptimizationPoint {
  price: number;
  churn: number;
  profit: number;
  customersRemaining: number;
}

export interface OptimalPriceResponse {
  product: MlProduct;
  currentPrice: number;
  optimalPrice: number;
  currentProfit: number;
  optimalProfit: number;
  profitIncrease: number;
  churnIncrease: number;
  modelAccuracy: number;
  recommendation: string;
  curve: OptimizationPoint[];
  costPerCustomer: number;
}

export interface WhatIfResponse {
  product: MlProduct;
  newPrice: number;
  predictedChurn: number;
  predictedChurnProbability: number;
  predictedProfit: number;
  profitChange: number;
  customersLost: number;
  customersRemaining: number;
  recommendation: string;
}

export interface ElasticityResponse {
  product: MlProduct;
  elasticity: number;
  classification: string;
  churnAt150: number;
  churnAt175: number;
  churnAt200: number;
  interpretation: string;
}
