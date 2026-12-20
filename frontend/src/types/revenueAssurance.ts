export interface RevenueAssuranceKpis {
  totalTransactions: number;
  passedTransactions: number;
  undercharges: number;
  overcharges: number;
  reconciliationExceptions: number;
  passRate: number;
  underchargeRate: number;
  overchargeRate: number;
  exceptionRate: number;
  totalUndercharged: number;
  totalOvercharged: number;
  netLeakage: number;
  openInvestigations: number;
  inProgressInvestigations: number;
  resolvedInvestigations: number;
  investigationResolutionRate: number;
}
export interface RevenueAssuranceSummary {
  totalTransactions: number;
  passedTransactions: number;
  undercharges: number;
  overcharges: number;
  totalUndercharged: number;
  totalOvercharged: number;
  netDifference: number;
  openInvestigations: number;
  inProgressInvestigations: number;
  resolvedInvestigations: number;
  leakageByProduct: Record<string, number>;
}

export type ExceptionStatus =
  | 'MISSING_ACTUAL'
  | 'NO_VALID_PRICE';

export interface RevenueAssuranceException {
  id: number;
  chargeRecordId: number;
  product: string | null;
  glCode: string | null;
  status: ExceptionStatus;
  reason: string | null;
  expectedCharge: number | null;
  actualCharged: number | null;
  checkedAt: string | null;
}

export interface ExceptionReport {
  totalExceptions: number;
  exceptions: RevenueAssuranceException[];
}

export interface ReconciliationSummary {
  totalLeakCount: number;
  totalLeakAmount: number;
  underchargeAmount: number;
  overchargeAmount: number;
  underchargeCount: number;
  overchargeCount: number;
  byProduct: Record<string, number>;
  byGl: Record<string, number>;
  unpricedCount: number;
  processed: number;
}