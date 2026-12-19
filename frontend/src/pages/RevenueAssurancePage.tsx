import { useCallback, useEffect, useMemo, useState } from 'react';
import { apiRequest } from '../services/api';
import { dashboardApi } from '../services/dashboard';
import type {
  ExceptionReport,
  RevenueAssuranceSummary,
} from '../types/revenueAssurance';

interface LeakageRecord {
  id: number;
  chargeRecordId: number;
  glCode: string | null;
  product: string | null;
  expectedCharge: number | null;
  actualCharged: number | null;
  leakAmount: number | null;
  status: string;
  reason: string | null;
  checkedAt: string | null;
}

const money = new Intl.NumberFormat('en-ZA', {
  style: 'currency',
  currency: 'ZAR',
});

function formatMoney(value: number | null | undefined) {
  return value == null ? '—' : money.format(value);
}

function formatDate(value: string | null) {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? value
    : date.toLocaleString('en-ZA');
}

function formatLabel(value: string | null) {
  return value?.replace(/_/g, ' ') ?? '—';
}

export default function RevenueAssurancePage() {
  const [records, setRecords] = useState<LeakageRecord[]>([]);
  const [summary, setSummary] =
    useState<RevenueAssuranceSummary | null>(null);
  const [report, setReport] = useState<ExceptionReport | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState('');
  const [product, setProduct] = useState('ALL');
  const [reason, setReason] = useState('ALL');
  const [refreshKey, setRefreshKey] = useState(0);

  const refresh = useCallback(() => {
    setRefreshKey((value) => value + 1);
  }, []);

  useEffect(() => {
    let cancelled = false;

    async function load() {
      setLoading(true);
      setError(null);

      try {
        const [leaks, raSummary, exceptions] = await Promise.all([
          apiRequest<LeakageRecord[]>('/api/recompute/results'),
          dashboardApi.getSummary(),
          dashboardApi.getExceptions(),
        ]);

        if (!cancelled) {
          setRecords(leaks);
          setSummary(raSummary);
          setReport(exceptions);
        }
      } catch (err) {
        if (!cancelled) {
          setRecords([]);
          setSummary(null);
          setReport(null);
          setError(
            err instanceof Error ? err.message : 'Request failed'
          );
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    void load();
    return () => {
      cancelled = true;
    };
  }, [refreshKey]);

  const products = useMemo(
    () => Array.from(
      new Set(records.map((r) => r.product).filter(
        (p): p is string => p !== null
      ))
    ).sort(),
    [records]
  );

  const filtered = useMemo(() => {
    const query = search.trim().toLowerCase();

    return records.filter((record) => {
      const matchesProduct =
        product === 'ALL' || record.product === product;

      const matchesReason =
        reason === 'ALL' || record.reason === reason;

      const searchable = [
        record.chargeRecordId,
        record.product,
        record.glCode,
        record.reason,
        record.status,
      ].join(' ').toLowerCase();

      return matchesProduct &&
        matchesReason &&
        searchable.includes(query);
    });
  }, [records, product, reason, search]);

  return (
    <div className="ra-page">
      <header className="topbar">
        <div>
          <div className="eyebrow">
            WORKSPACE / REVENUE ASSURANCE
          </div>
          <h1>Revenue Assurance</h1>
          <p className="subtitle">
            Investigate pricing discrepancies and processing exceptions.
          </p>
        </div>
        <button
          className="refresh-button"
          onClick={refresh}
          disabled={loading}
        >
          {loading ? 'Loading...' : '↻ Refresh data'}
        </button>
      </header>

      {error && (
        <div className="error-banner" role="alert">
          <strong>Unable to load Revenue Assurance data</strong>
          <p>{error}</p>
        </div>
      )}

      {loading && (
        <div className="loading-panel" role="status">
          Loading reconciliation records...
        </div>
      )}

      {summary && report && (
        <>
          <section className="metrics-grid">
            <div className="metric-card">
              <p className="metric-label">Leakage Records</p>
              <strong className="metric-value">{records.length}</strong>
              <p className="metric-detail">Undercharges and overcharges</p>
            </div>
            <div className="metric-card danger">
              <p className="metric-label">Total Undercharged</p>
              <strong className="metric-value">
                {formatMoney(summary.totalUndercharged)}
              </strong>
              <p className="metric-detail">
                {summary.undercharges} transactions
              </p>
            </div>
            <div className="metric-card warning">
              <p className="metric-label">Total Overcharged</p>
              <strong className="metric-value">
                {formatMoney(summary.totalOvercharged)}
              </strong>
              <p className="metric-detail">
                {summary.overcharges} transactions
              </p>
            </div>
            <div className="metric-card">
              <p className="metric-label">Processing Exceptions</p>
              <strong className="metric-value">
                {report.totalExceptions}
              </strong>
              <p className="metric-detail">
                Missing actual / no valid price
              </p>
            </div>
          </section>

          <section className="panel exceptions-panel">
            <div className="panel-heading">
              <div>
                <h2>Revenue Leakage Records</h2>
                <p>Reconciliation discrepancies returned by Spring Boot</p>
              </div>
              <span className="count-pill">
                {filtered.length} of {records.length}
              </span>
            </div>

            <div className="ra-filters">
              <input
                aria-label="Search leakage records"
                placeholder="Search transaction, GL code, product..."
                value={search}
                onChange={(event) => setSearch(event.target.value)}
              />

              <select
                aria-label="Filter product"
                value={product}
                onChange={(event) => setProduct(event.target.value)}
              >
                <option value="ALL">All products</option>
                {products.map((p) => (
                  <option key={p} value={p}>
                    {formatLabel(p)}
                  </option>
                ))}
              </select>

              <select
                aria-label="Filter discrepancy type"
                value={reason}
                onChange={(event) => setReason(event.target.value)}
              >
                <option value="ALL">All discrepancies</option>
                <option value="UNDERCHARGE">Undercharges</option>
                <option value="OVERCHARGE">Overcharges</option>
              </select>
            </div>

            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Transaction</th>
                    <th>Product</th>
                    <th>GL Code</th>
                    <th>Expected</th>
                    <th>Actual</th>
                    <th>Difference</th>
                    <th>Reason</th>
                    <th>Checked At</th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.length === 0 ? (
                    <tr>
                      <td colSpan={8} className="empty-state">
                        No matching leakage records.
                      </td>
                    </tr>
                  ) : filtered.map((record) => (
                    <tr key={record.id}>
                      <td>#{record.chargeRecordId}</td>
                      <td>{formatLabel(record.product)}</td>
                      <td>{record.glCode ?? '—'}</td>
                      <td>{formatMoney(record.expectedCharge)}</td>
                      <td>{formatMoney(record.actualCharged)}</td>
                      <td>{formatMoney(record.leakAmount)}</td>
                      <td>
                        <span className="status-pill">
                          {formatLabel(record.reason)}
                        </span>
                      </td>
                      <td>{formatDate(record.checkedAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>

          <section className="panel exceptions-panel">
            <div className="panel-heading">
              <div>
                <h2>Processing Exceptions</h2>
                <p>
                  Missing actual charges or unavailable pricing rules
                </p>
              </div>
              <span className="count-pill">
                {report.totalExceptions} records
              </span>
            </div>

            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Transaction</th>
                    <th>Product</th>
                    <th>GL Code</th>
                    <th>Status</th>
                    <th>Reason</th>
                    <th>Expected</th>
                    <th>Actual</th>
                  </tr>
                </thead>
                <tbody>
                  {report.exceptions.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="empty-state">
                        No processing exceptions.
                      </td>
                    </tr>
                  ) : report.exceptions.map((item) => (
                    <tr key={item.id}>
                      <td>#{item.chargeRecordId}</td>
                      <td>{formatLabel(item.product)}</td>
                      <td>{item.glCode ?? '—'}</td>
                      <td>
                        <span className="status-pill">
                          {formatLabel(item.status)}
                        </span>
                      </td>
                      <td>{item.reason ?? '—'}</td>
                      <td>{formatMoney(item.expectedCharge)}</td>
                      <td>{formatMoney(item.actualCharged)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}
    </div>
  );
}