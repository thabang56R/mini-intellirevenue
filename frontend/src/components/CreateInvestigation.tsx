import { useCallback, useEffect, useState } from 'react';
import { ApiError, apiRequest } from '../services/api';

interface LeakageRecord {
  id: number;
  chargeRecordId: number;
  product: string;
  glCode: string;
  expectedCharge: number;
  actualCharged: number;
  leakAmount: number;
  status: string;
  reason: string;
}

interface Props {
  existingChargeIds: number[];
  onCreated: () => Promise<void>;
}

function money(value: number): string {
  return new Intl.NumberFormat('en-ZA', {
    style: 'currency',
    currency: 'ZAR',
  }).format(value);
}

export default function CreateInvestigation({
  existingChargeIds,
  onCreated,
}: Props) {
  const [records, setRecords] = useState<LeakageRecord[]>([]);
  const [chargeId, setChargeId] = useState('');
  const [performedBy, setPerformedBy] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const loadRecords = useCallback(async () => {
    setLoading(true);
    setError(null);

    try {
      const data = await apiRequest<LeakageRecord[]>(
        '/api/recompute/results'
      );

      setRecords(data.filter((item) => item.status !== 'PASS'));
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to load reconciliation results'
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadRecords();
  }, [loadRecords]);

  const available = records.filter(
    (item) => !existingChargeIds.includes(item.chargeRecordId)
  );

  const selected = available.find(
    (item) => String(item.chargeRecordId) === chargeId
  );

  async function create(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (submitting) return;

    setError(null);
    setSuccess(null);

    const actor = performedBy.trim();

    if (!selected) {
      setError('Select an available reconciliation record.');
      return;
    }

    if (!actor) {
      setError('Performed by is required.');
      return;
    }

    const confirmed = window.confirm(
      `Create an investigation for charge record ${selected.chargeRecordId}?`
    );

    if (!confirmed) return;

    setSubmitting(true);

    try {
      const created = await apiRequest<{ id: number }>(
        '/api/investigations',
        {
          method: 'POST',
          body: JSON.stringify({
            chargeRecordId: selected.chargeRecordId,
            performedBy: actor,
          }),
        }
      );

      setChargeId('');
      setSuccess(
        `Investigation INV-${created.id} created successfully.`
      );

      try {
        await onCreated();
      } catch {
        setError(
          'Case created, but the dashboard could not refresh. ' +
          'Use Refresh Cases to reload it.'
        );
      }
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        setError(
          'An investigation already exists for this charge record. ' +
          'Refresh the dashboard.'
        );
      } else if (err instanceof ApiError && err.status === 404) {
        setError(
          'The reconciliation record was not found. Refresh the records.'
        );
      } else {
        setError(
          err instanceof Error
            ? err.message
            : 'Unable to create investigation'
        );
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="panel create-investigation">
      <div className="panel-heading">
        <div>
          <h2>Create Investigation</h2>
          <p>
            Open a case from an existing reconciliation discrepancy.
          </p>
        </div>
        <span className="count-pill">
          {available.length} available
        </span>
      </div>

      {loading ? (
        <p>Loading reconciliation records...</p>
      ) : (
        <form onSubmit={(event) => void create(event)}>
          <div className="create-investigation-grid">
            <label>
              Reconciliation Record
              <select
                value={chargeId}
                onChange={(event) => {
                  setChargeId(event.target.value);
                  setError(null);
                  setSuccess(null);
                }}
                required
                disabled={submitting || available.length === 0}
              >
                <option value="">Select a charge record</option>
                {available.map((record) => (
                  <option
                    key={record.id}
                    value={record.chargeRecordId}
                  >
                    Charge #{record.chargeRecordId} —
                    {' '}{record.product.replace(/_/g, ' ')} —
                    {' '}{money(record.leakAmount)}
                  </option>
                ))}
              </select>
            </label>

            <label>
              Performed By
              <input
                type="text"
                value={performedBy}
                onChange={(event) =>
                  setPerformedBy(event.target.value)
                }
                placeholder="Enter investigator name"
                maxLength={150}
                required
                disabled={submitting}
              />
            </label>
          </div>

          {selected && (
            <div className="create-investigation-preview">
              <h3>Reconciliation Details</h3>
              <div className="investigation-detail-grid">
                <div>
                  <span>Charge Record</span>
                  <strong>{selected.chargeRecordId}</strong>
                </div>
                <div>
                  <span>Product</span>
                  <strong>
                    {selected.product.replace(/_/g, ' ')}
                  </strong>
                </div>
                <div>
                  <span>Expected Charge</span>
                  <strong>{money(selected.expectedCharge)}</strong>
                </div>
                <div>
                  <span>Actual Charge</span>
                  <strong>{money(selected.actualCharged)}</strong>
                </div>
                <div>
                  <span>Difference</span>
                  <strong>{money(selected.leakAmount)}</strong>
                </div>
                <div>
                  <span>Reason</span>
                  <strong>{selected.reason}</strong>
                </div>
              </div>
            </div>
          )}

          <div className="create-investigation-actions">
            <button
              type="submit"
              className="validation-submit"
              disabled={
                submitting ||
                !selected ||
                !performedBy.trim()
              }
            >
              {submitting
                ? 'Creating...'
                : 'Create Investigation'}
            </button>

            <button
              type="button"
              className="investigation-view"
              onClick={() => void loadRecords()}
              disabled={submitting || loading}
            >
              Refresh Records
            </button>
          </div>

          {available.length === 0 && (
            <p className="create-investigation-note">
              No uninvestigated reconciliation records are available.
            </p>
          )}
        </form>
      )}

      {error && (
        <p className="create-investigation-error" role="alert">
          {error}
        </p>
      )}

      {success && (
        <p className="create-investigation-success" role="status">
          {success}
        </p>
      )}
    </section>
  );
}