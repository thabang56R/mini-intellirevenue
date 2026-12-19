import InvestigationsPage from './pages/InvestigationsPage';
import { useCallback, useEffect, useState } from 'react';
import { dashboardApi } from './services/dashboard';
import type {
  RevenueAssuranceSummary,
  ExceptionReport,
  ReconciliationSummary,
} from './types/revenueAssurance';
import RevenueAssurancePage from './pages/RevenueAssurancePage';
import PricingManagementPage from './pages/PricingManagementPage';
import './App.css';

type DashboardData = {
  summary: RevenueAssuranceSummary;
  exceptions: ExceptionReport;
  reconciliation: ReconciliationSummary;
};

const currency = new Intl.NumberFormat('en-ZA', {
  style: 'currency',
  currency: 'ZAR',
});

const integer = new Intl.NumberFormat('en-ZA');

function formatMoney(value: number | null | undefined) {
  return value == null ? '—' : currency.format(value);
}

function formatDate(value: string | null) {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? value
    : date.toLocaleString('en-ZA');
}

function MetricCard({
  label,
  value,
  detail,
  tone = 'default',
}: {
  label: string;
  value: string;
  detail?: string;
  tone?: 'default' | 'warning' | 'danger' | 'success';
}) {
  return (
    <article className={`metric-card ${tone}`}>
      <p className="metric-label">{label}</p>
      <strong className="metric-value">{value}</strong>
      {detail && <p className="metric-detail">{detail}</p>}
    </article>
  );
}

function App() {
  const [activePage, setActivePage] = useState<'dashboard' | 'ra' | 'pricing' | 'investigations'>('dashboard');
  const [data, setData] = useState<DashboardData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [lastUpdated, setLastUpdated] = useState<Date | null>(null);
  const [refreshKey, setRefreshKey] = useState(0);

  const refresh = useCallback(() => {
    setRefreshKey((key) => key + 1);
  }, []);

  useEffect(() => {
    let cancelled = false;

    async function loadDashboard() {
      setLoading(true);
      setError(null);

      try {
        const [summary, exceptions, reconciliation] =
          await Promise.all([
            dashboardApi.getSummary(),
            dashboardApi.getExceptions(),
            dashboardApi.getReconciliation(),
          ]);

        if (!cancelled) {
          setData({ summary, exceptions, reconciliation });
          setLastUpdated(new Date());
        }
      } catch (err) {
        if (!cancelled) {
          setData(null);
          setError(
            err instanceof Error
              ? err.message
              : 'Unable to load dashboard data.'
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    void loadDashboard();

    return () => {
      cancelled = true;
    };
  }, [refreshKey]);

  const summary = data?.summary;
  const reconciliation = data?.reconciliation;
  const exceptions = data?.exceptions;

  const productLeakage = Object.entries(
    summary?.leakageByProduct ?? {}
  ).sort((a, b) => b[1] - a[1]);

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-symbol">IR</div>
          <div>
            <strong>Mini-IntelliRevenue</strong>
            <span>Pricing & Revenue Assurance</span>
          </div>
        </div>

        <div className="nav-heading">WORKSPACE</div>
        <nav aria-label="Main navigation">
          <button type="button" className={`nav-link ${activePage === "dashboard" ? "active" : "muted"}`} onClick={() => setActivePage("dashboard")}>▦ &nbsp; Dashboard</button>
          <button type="button" className={`nav-link ${activePage === "pricing" ? "active" : "muted"}`} onClick={() => setActivePage("pricing")}>◈ &nbsp; Pricing Management</button>
          <button type="button" className={`nav-link ${activePage === "ra" ? "active" : "muted"}`} onClick={() => setActivePage("ra")}>◎ &nbsp; Revenue Assurance</button>
          <button type="button" className={`nav-link ${activePage === "investigations" ? "active" : "muted"}`} onClick={() => setActivePage("investigations")}>Investigations</button>
          <div className="nav-link muted">▤ &nbsp; ML Optimization</div>
        </nav>

        <div className="sidebar-footer">
          <span className="status-dot" />
          Spring Boot API Integration
          <small>Development environment</small>
        </div>
      </aside>

      <main className="main-content">
        {activePage === "pricing" ? (
          <PricingManagementPage />
        ) : activePage === "ra" ? (
          <RevenueAssurancePage />
        ) : activePage === "investigations" ? (
          <InvestigationsPage />
        ) : (
          <>
        <header className="topbar">
          <div>
            <div className="eyebrow">OVERVIEW / REVENUE ASSURANCE</div>
            <h1>Revenue Assurance Dashboard</h1>
            <p className="subtitle">
              Monitor pricing accuracy, revenue leakage and investigations.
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
            <strong>Unable to retrieve backend data</strong>
            <p>{error}</p>
            <p>
              Check that Spring Boot is running on port 8080
              and that the database is accessible.
            </p>
          </div>
        )}

        {loading && !data && (
          <div className="loading-panel" role="status">
            Loading live Revenue Assurance metrics...
          </div>
        )}

        {data && summary && reconciliation && exceptions && (
          <>
            <section className="metrics-grid" aria-label="Key metrics">
              <MetricCard
                label="Processed Transactions"
                value={integer.format(summary.totalTransactions)}
                detail="Latest reconciliation results"
              />
              <MetricCard
                label="Passed Transactions"
                value={integer.format(summary.passedTransactions)}
                detail="Matched expected charges"
                tone="success"
              />
              <MetricCard
                label="Undercharges"
                value={integer.format(summary.undercharges)}
                detail={formatMoney(summary.totalUndercharged)}
                tone="danger"
              />
              <MetricCard
                label="Overcharges"
                value={integer.format(summary.overcharges)}
                detail={formatMoney(summary.totalOvercharged)}
                tone="warning"
              />
              <MetricCard
                label="Net Revenue Difference"
                value={formatMoney(summary.netDifference)}
                detail="Undercharged minus overcharged"
              />
              <MetricCard
                label="Processing Exceptions"
                value={integer.format(exceptions.totalExceptions)}
                detail="Missing actual / no valid price"
                tone="warning"
              />
            </section>

            <div className="content-grid">
              <section className="panel">
                <div className="panel-heading">
                  <div>
                    <h2>Undercharges by Product</h2>
                    <p>Positive revenue leakage amounts</p>
                  </div>
                </div>

                {productLeakage.length === 0 ? (
                  <p className="empty-state">
                    No product-level undercharges reported.
                  </p>
                ) : (
                  <div className="product-list">
                    {productLeakage.map(([product, amount]) => {
                      const max = Math.max(
                        ...productLeakage.map((entry) => entry[1]),
                        1
                      );

                      return (
                        <div className="product-item" key={product}>
                          <div className="product-labels">
                            <span>{product.replace(/_/g, ' ')}</span>
                            <strong>{formatMoney(amount)}</strong>
                          </div>
                          <div className="progress-track">
                            <div
                              className="progress-fill"
                              style={{
                                width: `${Math.max(
                                  0,
                                  (amount / max) * 100
                                )}%`,
                              }}
                            />
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </section>

              <section className="panel">
                <div className="panel-heading">
                  <div>
                    <h2>Investigation Status</h2>
                    <p>Case management overview</p>
                  </div>
                </div>

                <div className="investigation-list">
                  <div>
                    <span>Open</span>
                    <strong>{summary.openInvestigations}</strong>
                  </div>
                  <div>
                    <span>In Progress</span>
                    <strong>{summary.inProgressInvestigations}</strong>
                  </div>
                  <div>
                    <span>Resolved</span>
                    <strong>{summary.resolvedInvestigations}</strong>
                  </div>
                </div>

                <div className="reconciliation-note">
                  <span>Reconciliation discrepancies</span>
                  <strong>
                    {integer.format(reconciliation.totalLeakCount)}
                  </strong>
                </div>
              </section>
            </div>

            <section className="panel exceptions-panel">
              <div className="panel-heading">
                <div>
                  <h2>Revenue Assurance Exceptions</h2>
                  <p>
                    Transactions requiring review due to missing charges
                    or unavailable prices
                  </p>
                </div>
                <span className="count-pill">
                  {exceptions.totalExceptions} exceptions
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
                      <th>Expected</th>
                      <th>Actual</th>
                      <th>Checked At</th>
                    </tr>
                  </thead>
                  <tbody>
                    {exceptions.exceptions.length === 0 ? (
                      <tr>
                        <td colSpan={7} className="empty-state">
                          No processing exceptions found.
                        </td>
                      </tr>
                    ) : (
                      exceptions.exceptions.map((item) => (
                        <tr key={item.id}>
                          <td>#{item.chargeRecordId}</td>
                          <td>{item.product ?? '—'}</td>
                          <td>{item.glCode ?? '—'}</td>
                          <td>
                            <span className="status-pill">
                              {item.status.replace(/_/g, ' ')}
                            </span>
                          </td>
                          <td>{formatMoney(item.expectedCharge)}</td>
                          <td>{formatMoney(item.actualCharged)}</td>
                          <td>{formatDate(item.checkedAt)}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </section>

            <footer className="dashboard-footer">
              <span>Source: Mini-IntelliRevenue Spring Boot API</span>
              <span>
                {lastUpdated
                  ? `Last refreshed: ${lastUpdated.toLocaleTimeString('en-ZA')}`
                  : 'Not yet refreshed'}
              </span>
            </footer>
          </>
        )}
          </>
        )}
      </main>
    </div>
  );
}

export default App;