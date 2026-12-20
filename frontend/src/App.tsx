import InvestigationsPage from './pages/InvestigationsPage';
import { useCallback, useEffect, useState } from 'react';
import { dashboardApi } from './services/dashboard';
import type {
  RevenueAssuranceSummary,
  ExceptionReport,
  ReconciliationSummary,
  RevenueAssuranceKpis,
} from './types/revenueAssurance';
import RevenueAssurancePage from './pages/RevenueAssurancePage';
import PricingManagementPage from './pages/PricingManagementPage';
import MlOptimisationPage from './pages/MlOptimisationPage';
import './App.css';

type DashboardData = {
  summary: RevenueAssuranceSummary;
  exceptions: ExceptionReport;
  reconciliation: ReconciliationSummary;
  kpis: RevenueAssuranceKpis;
};

const currency = new Intl.NumberFormat('en-ZA', {
  style: 'currency',
  currency: 'ZAR',
});

const integer = new Intl.NumberFormat('en-ZA');

function formatMoney(value: number | null | undefined) {
  return value == null ? 'â€”' : currency.format(value);
}

function formatDate(value: string | null) {
  if (!value) return 'â€”';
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

type NavIconName = 'dashboard' | 'pricing' | 'assurance' | 'investigations' | 'ml';

function NavIcon({ name }: { name: NavIconName }) {
  const paths: Record<NavIconName, React.ReactNode> = {
    dashboard: (
      <>
        <rect x="3" y="3" width="7" height="7" rx="1.5" />
        <rect x="14" y="3" width="7" height="7" rx="1.5" />
        <rect x="3" y="14" width="7" height="7" rx="1.5" />
        <rect x="14" y="14" width="7" height="7" rx="1.5" />
      </>
    ),
    pricing: (
      <>
        <path d="M3 17l6-6 4 4 8-8" />
        <path d="M15 7h6v6" />
      </>
    ),
    assurance: (
      <>
        <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />
        <path d="m9 12 2 2 4-4" />
      </>
    ),
    investigations: (
      <>
        <circle cx="10.5" cy="10.5" r="6.5" />
        <path d="m16 16 5 5" />
        <path d="M8 10.5h5" />
      </>
    ),
    ml: (
      <>
        <rect x="4" y="4" width="16" height="16" rx="3" />
        <path d="M9 9h6v6H9z" />
        <path d="M9 1v3M15 1v3M9 20v3M15 20v3M1 9h3M1 15h3M20 9h3M20 15h3" />
      </>
    ),
  };

  return (
    <svg
      className="nav-icon"
      width="19"
      height="19"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {paths[name]}
    </svg>
  );
}
function App() {
  const [activePage, setActivePage] = useState<'dashboard' | 'ra' | 'pricing' | 'investigations' | 'ml'>('dashboard');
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
        const [summary, exceptions, reconciliation, kpis] =
          await Promise.all([
            dashboardApi.getSummary(),
            dashboardApi.getExceptions(),
            dashboardApi.getReconciliation(),
            dashboardApi.getKpis(),
          ]);

        if (!cancelled) {
          setData({ summary, exceptions, reconciliation, kpis });
          setLastUpdated(new Date());
        }
      } catch (err) {
        if (!cancelled) {
          // Preserve the last successful snapshot if a refresh fails.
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
  const kpis = data?.kpis;

  const productLeakage = Object.entries(
    summary?.leakageByProduct ?? {}
  ).sort((a, b) => b[1] - a[1]);

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-symbol">
            <img
              src="/mini-intellirevenue-logo.svg"
              alt="Mini-IntelliRevenue logo"
              className="brand-logo"
            />
          </div>
          <div>
            <strong>Mini-IntelliRevenue</strong>
            <span>Pricing & Revenue Assurance</span>
          </div>
        </div>

        <div className="nav-heading">WORKSPACE</div>
        <nav aria-label="Main navigation" className="bank-nav">
          <button
            type="button"
            className={`nav-link ${activePage === 'dashboard' ? 'active' : 'muted'}`}
            aria-current={activePage === 'dashboard' ? 'page' : undefined}
            onClick={() => setActivePage('dashboard')}
          >
            <NavIcon name="dashboard" />
            <span>Dashboard</span>
          </button>

          <button
            type="button"
            className={`nav-link ${activePage === 'pricing' ? 'active' : 'muted'}`}
            aria-current={activePage === 'pricing' ? 'page' : undefined}
            onClick={() => setActivePage('pricing')}
          >
            <NavIcon name="pricing" />
            <span>Pricing Management</span>
          </button>

          <button
            type="button"
            className={`nav-link ${activePage === 'ra' ? 'active' : 'muted'}`}
            aria-current={activePage === 'ra' ? 'page' : undefined}
            onClick={() => setActivePage('ra')}
          >
            <NavIcon name="assurance" />
            <span>Revenue Assurance</span>
          </button>

          <button
            type="button"
            className={`nav-link ${activePage === 'investigations' ? 'active' : 'muted'}`}
            aria-current={activePage === 'investigations' ? 'page' : undefined}
            onClick={() => setActivePage('investigations')}
          >
            <NavIcon name="investigations" />
            <span>Investigations</span>
          </button>

          <button
            type="button"
            className={`nav-link ${activePage === 'ml' ? 'active' : 'muted'}`}
            aria-current={activePage === 'ml' ? 'page' : undefined}
            onClick={() => setActivePage('ml')}
          >
            <NavIcon name="ml" />
            <span>ML Optimisation</span>
          </button>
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
        ) : activePage === "ml" ? (
          <MlOptimisationPage />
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
            aria-busy={loading}
            aria-label={loading ? 'Refreshing dashboard data' : 'Refresh dashboard data'}
          >
            {loading ? 'Loading...' : 'â†» Refresh data'}
          </button>
        </header>

        {error && (
          <div className="error-banner" role="alert">
            <strong>
              {data
                ? 'Dashboard refresh failed â€” showing last successful data'
                : 'Unable to retrieve backend data'}
            </strong>
            <p>{error}</p>
            <p>
              {data
                ? 'The figures below may be outdated. Check the API connection and try refreshing again.'
                : 'Check that Spring Boot is running on port 8080 and that the database is accessible.'}
            </p>
          </div>
        )}

        {loading && !data && (
          <div className="loading-panel" role="status">
            Loading live Revenue Assurance metrics...
          </div>
        )}

        {data && summary && reconciliation && exceptions && kpis && (
          <>
            <div className="dashboard-section-heading">
              <div>
                <span className="section-kicker">FINANCIAL OPERATIONS</span>
                <h2>Transaction Overview</h2>
                <p>Latest reconciliation results and revenue differences</p>
              </div>
            </div>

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

            <div className="dashboard-section-heading">
              <div>
                <span className="section-kicker">PERFORMANCE MONITORING</span>
                <h2>Revenue Assurance Performance</h2>
                <p>Reconciliation accuracy, leakage and investigation resolution</p>
              </div>
            </div>

            <section className="metrics-grid" aria-label="Revenue Assurance KPI rates">
              <MetricCard
                label="Pass Rate"
                value={`${Number(kpis.passRate).toFixed(2)}%`}
                detail="Transactions passing reconciliation"
                tone="success"
              />
              <MetricCard
                label="Undercharge Rate"
                value={`${Number(kpis.underchargeRate).toFixed(2)}%`}
                detail="Transactions with revenue leakage"
                tone="danger"
              />
              <MetricCard
                label="Exception Rate"
                value={`${Number(kpis.exceptionRate).toFixed(2)}%`}
                detail="Transactions requiring review"
                tone="warning"
              />
              <MetricCard
                label="Investigation Resolution Rate"
                value={`${Number(kpis.investigationResolutionRate).toFixed(2)}%`}
                detail="Resolved investigation cases"
                tone="success"
              />
            </section>
            {/* PHASE 11.9.2 RECONCILIATION PERFORMANCE */}
            <section className="panel reconciliation-performance-panel">
              <div className="panel-heading">
                <div>
                  <h2>Reconciliation Performance</h2>
                  <p>Transaction classification from the latest reconciliation</p>
                </div>
              </div>

              <div className="reconciliation-performance-grid">
                {[
                  {
                    label: 'Passed',
                    count: kpis.passedTransactions,
                    rate: kpis.passRate,
                    className: 'passed',
                  },
                  {
                    label: 'Undercharged',
                    count: kpis.undercharges,
                    rate: kpis.underchargeRate,
                    className: 'undercharged',
                  },
                  {
                    label: 'Overcharged',
                    count: kpis.overcharges,
                    rate: kpis.overchargeRate,
                    className: 'overcharged',
                  },
                  {
                    label: 'Exceptions',
                    count: kpis.reconciliationExceptions,
                    rate: kpis.exceptionRate,
                    className: 'exceptions',
                  },
                ].map((item) => (
                  <div
                    className={`reconciliation-performance-item ${item.className}`}
                    key={item.label}
                  >
                    <div className="reconciliation-performance-labels">
                      <span>{item.label}</span>
                      <strong>{integer.format(item.count)}</strong>
                    </div>
                    <div
                      className="reconciliation-performance-track"
                      role="progressbar"
                      aria-label={`${item.label} rate`}
                      aria-valuemin={0}
                      aria-valuemax={100}
                      aria-valuenow={Math.max(
                        0,
                        Math.min(100, Number(item.rate) || 0)
                      )}
                    >
                      <div
                        className="reconciliation-performance-fill"
                        style={{
                          width: `${Math.max(
                            0,
                            Math.min(100, Number(item.rate) || 0)
                          )}%`,
                        }}
                      />
                    </div>
                    <span className="reconciliation-performance-rate">
                      {Number(item.rate).toFixed(2)}%
                    </span>
                  </div>
                ))}
              </div>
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
                          <td>{item.product ?? 'â€”'}</td>
                          <td>{item.glCode ?? 'â€”'}</td>
                          <td>
                            <span
                              className={`status-pill phase1194-exception-status ${
                                item.status === 'MISSING_ACTUAL'
                                  ? 'missing-actual'
                                  : item.status === 'NO_VALID_PRICE'
                                    ? 'no-valid-price'
                                    : ''
                              }`}
                            >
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
