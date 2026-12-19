import UpdateInvestigation from '../components/UpdateInvestigation';
import CreateInvestigation from '../components/CreateInvestigation';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { apiRequest } from '../services/api';

type InvestigationStatus = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED';

interface InvestigationCase {
  id: number;
  chargeRecordId: number;
  classification: string | null;
  expectedCharge: number | null;
  actualCharge: number | null;
  difference: number | null;
  status: InvestigationStatus;
  assignedTo: string | null;
  rootCause: string | null;
  resolution: string | null;
  createdAt: string;
  updatedAt: string;
}

interface InvestigationAudit {
  id: number;
  investigationId: number;
  action: string;
  performedBy: string;
  details: string;
  createdAt: string;
}

function formatMoney(value: number | null): string {
  if (value === null || value === undefined) return '—';

  return new Intl.NumberFormat('en-ZA', {
    style: 'currency',
    currency: 'ZAR',
  }).format(value);
}

function formatDate(value: string | null): string {
  if (!value) return '—';

  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? value
    : date.toLocaleString('en-ZA');
}

function readable(value: string | null): string {
  return value ? value.replace(/_/g, ' ') : '—';
}

export default function InvestigationsPage() {
  const [cases, setCases] = useState<InvestigationCase[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [audit, setAudit] = useState<InvestigationAudit[]>([]);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [auditLoading, setAuditLoading] = useState(false);
  const [auditVersion, setAuditVersion] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [auditError, setAuditError] = useState<string | null>(null);

  const loadCases = useCallback(async () => {
    setLoading(true);
    setError(null);

    try {
      const data = await apiRequest<InvestigationCase[]>(
        '/api/investigations'
      );
      setCases(data);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Failed to load investigations'
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadCases();
  }, [loadCases]);

  useEffect(() => {
    if (selectedId === null) {
      return;
    }

    let cancelled = false;

    async function loadAudit() {
      setAuditLoading(true);
      setAuditError(null);
      setAudit([]);

      try {
        const data = await apiRequest<InvestigationAudit[]>(
          `/api/investigations/${selectedId}/audit`
        );

        if (!cancelled) {
          setAudit(data);
        }
      } catch (err) {
        if (!cancelled) {
          setAuditError(
            err instanceof Error ? err.message : 'Failed to load audit history'
          );
        }
      } finally {
        if (!cancelled) {
          setAuditLoading(false);
        }
      }
    }

    void loadAudit();

    return () => {
      cancelled = true;
    };
  }, [selectedId, auditVersion]);

  const summary = useMemo(() => ({
    total: cases.length,
    open: cases.filter((item) => item.status === 'OPEN').length,
    inProgress: cases.filter(
      (item) => item.status === 'IN_PROGRESS'
    ).length,
    resolved: cases.filter(
      (item) => item.status === 'RESOLVED'
    ).length,
  }), [cases]);

  const filtered = useMemo(() => {
    const query = search.trim().toLowerCase();

    return cases.filter((item) => {
      const matchesStatus =
        statusFilter === 'ALL' || item.status === statusFilter;

      const searchable = [
        item.id,
        item.chargeRecordId,
        item.classification,
        item.assignedTo,
        item.status,
      ].join(' ').toLowerCase();

      return matchesStatus && searchable.includes(query);
    });
  }, [cases, search, statusFilter]);

  const selected = cases.find((item) => item.id === selectedId);

  async function refreshInvestigation() {
    await loadCases();
    setAuditVersion((previous) => previous + 1);
  }

  return (
    <div className="investigations-page">
      <header className="investigations-header">
        <div>
          <div className="eyebrow">REVENUE ASSURANCE / INVESTIGATIONS</div>
          <h1>Investigation Management</h1>
          <p className="subtitle">
            Track revenue discrepancies, case ownership and audit history.
          </p>
        </div>

        <button
          className="refresh-button"
          type="button"
          onClick={() => void loadCases()}
          disabled={loading}
        >
          {loading ? 'Refreshing...' : 'Refresh Cases'}
        </button>
      </header>

      <CreateInvestigation
        existingChargeIds={cases.map((item) => item.chargeRecordId)}
        onCreated={loadCases}
      />
      <div className="investigation-summary-grid">
        <div className="panel investigation-stat">
          <span>Total Investigations</span>
          <strong>{summary.total}</strong>
        </div>
        <div className="panel investigation-stat">
          <span>Open</span>
          <strong>{summary.open}</strong>
        </div>
        <div className="panel investigation-stat">
          <span>In Progress</span>
          <strong>{summary.inProgress}</strong>
        </div>
        <div className="panel investigation-stat">
          <span>Resolved</span>
          <strong>{summary.resolved}</strong>
        </div>
      </div>

      <section className="panel investigation-table-panel">
        <div className="panel-heading">
          <div>
            <h2>Investigation Cases</h2>
            <p>Cases retrieved from the Spring Boot API</p>
          </div>
          <span className="count-pill">{filtered.length} cases</span>
        </div>

        <div className="investigation-filters">
          <input
            type="search"
            placeholder="Search case, charge record or assignee..."
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            aria-label="Search investigations"
          />

          <select
            value={statusFilter}
            onChange={(event) => setStatusFilter(event.target.value)}
            aria-label="Filter by investigation status"
          >
            <option value="ALL">All Statuses</option>
            <option value="OPEN">Open</option>
            <option value="IN_PROGRESS">In Progress</option>
            <option value="RESOLVED">Resolved</option>
          </select>
        </div>

        {error && (
          <div className="simulator-warning" role="alert">
            {error}
          </div>
        )}

        {loading ? (
          <div className="investigation-empty">Loading investigations...</div>
        ) : cases.length === 0 ? (
          <div className="investigation-empty">
            <h3>No investigations yet</h3>
            <p>
              No investigation cases exist in PostgreSQL.
              Revenue discrepancies can be used to create cases
              in the next phase.
            </p>
          </div>
        ) : filtered.length === 0 ? (
          <div className="investigation-empty">
            No investigations match the current filters.
          </div>
        ) : (
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>Case</th>
                  <th>Charge Record</th>
                  <th>Classification</th>
                  <th>Difference</th>
                  <th>Status</th>
                  <th>Assigned To</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((item) => (
                  <tr key={item.id}>
                    <td>INV-{item.id}</td>
                    <td>{item.chargeRecordId}</td>
                    <td>{readable(item.classification)}</td>
                    <td>{formatMoney(item.difference)}</td>
                    <td>
                      <span className="investigation-status">
                        {readable(item.status)}
                      </span>
                    </td>
                    <td>{item.assignedTo || 'Unassigned'}</td>
                    <td>
                      <button
                        type="button"
                        className="investigation-view"
                        onClick={() => setSelectedId(item.id)}
                      >
                        View Details
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {selected && (
        <section className="panel investigation-details">
          <div className="panel-heading">
            <div>
              <h2>Investigation INV-{selected.id}</h2>
              <p>Case details and recorded audit history</p>
            </div>
            <button
              className="investigation-view"
              type="button"
              onClick={() => setSelectedId(null)}
            >
              Close
            </button>
          </div>

          <div className="investigation-detail-grid">
            <div><span>Charge Record</span><strong>{selected.chargeRecordId}</strong></div>
            <div><span>Status</span><strong>{readable(selected.status)}</strong></div>
            <div><span>Classification</span><strong>{readable(selected.classification)}</strong></div>
            <div><span>Assigned To</span><strong>{selected.assignedTo || 'Unassigned'}</strong></div>
            <div><span>Expected Charge</span><strong>{formatMoney(selected.expectedCharge)}</strong></div>
            <div><span>Actual Charge</span><strong>{formatMoney(selected.actualCharge)}</strong></div>
            <div><span>Difference</span><strong>{formatMoney(selected.difference)}</strong></div>
            <div><span>Created At</span><strong>{formatDate(selected.createdAt)}</strong></div>
          </div>

          <div className="investigation-notes">
            <div>
              <h3>Root Cause</h3>
              <p>{selected.rootCause || 'Not yet recorded'}</p>
            </div>
            <div>
              <h3>Resolution</h3>
              <p>{selected.resolution || 'Not yet recorded'}</p>
            </div>
          </div>

          <UpdateInvestigation
            key={selected.id}
            investigation={selected}
            onUpdated={refreshInvestigation}
          />

          <h3>Audit History</h3>

          {auditLoading ? (
            <p>Loading audit history...</p>
          ) : auditError ? (
            <p role="alert">{auditError}</p>
          ) : audit.length === 0 ? (
            <p>No audit records found.</p>
          ) : (
            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Action</th>
                    <th>Performed By</th>
                    <th>Details</th>
                    <th>Timestamp</th>
                  </tr>
                </thead>
                <tbody>
                  {audit.map((item) => (
                    <tr key={item.id}>
                      <td>{item.action}</td>
                      <td>{item.performedBy}</td>
                      <td>{item.details}</td>
                      <td>{formatDate(item.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </div>
  );
}