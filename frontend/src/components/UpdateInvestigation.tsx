import { useState } from 'react';
import type { FormEvent } from 'react';
import { apiRequest } from '../services/api';

type Status = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED';

interface Investigation {
  id: number;
  status: Status;
  assignedTo: string | null;
  rootCause: string | null;
  resolution: string | null;
}

interface Props {
  investigation: Investigation;
  onUpdated: () => Promise<void>;
}

const PLACEHOLDERS = new Set([
  'pending',
  'in progress',
  'tbd',
  'n/a',
  'na',
  'none',
  'unknown',
  'to be confirmed',
  'not yet recorded',
  'not applicable',
]);

function validateMeaningfulText(
  value: string,
  field: string,
  minimumLength: number
): string | null {
  if (!value.trim()) {
    return `${field} is required before resolving a case.`;
  }

  const normalized = value
    .trim()
    .replace(/\s+/g, ' ')
    .toLowerCase();

  if (PLACEHOLDERS.has(normalized)) {
    return `${field} must contain a meaningful explanation.`;
  }

  if (normalized.length < minimumLength) {
    return `${field} must contain at least ${minimumLength} characters.`;
  }

  return null;
}

export default function UpdateInvestigation({
  investigation,
  onUpdated,
}: Props) {
  const [status, setStatus] = useState<Status>(
    investigation.status
  );
  const [assignedTo, setAssignedTo] = useState(
    investigation.assignedTo ?? ''
  );
  const [rootCause, setRootCause] = useState(
    investigation.rootCause ?? ''
  );
  const [resolution, setResolution] = useState(
    investigation.resolution ?? ''
  );
  const [performedBy, setPerformedBy] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (saving) return;

    setError(null);
    setSuccess(null);

    const actor = performedBy.trim();
    const assignee = assignedTo.trim();
    const cause = rootCause.trim();
    const fix = resolution.trim();

    if (!actor) {
      setError('Performed By is required for the audit trail.');
      return;
    }

    if (status === 'RESOLVED') {
      const rootCauseError = validateMeaningfulText(
        cause,
        'Root cause',
        15
      );

      if (rootCauseError) {
        setError(rootCauseError);
        return;
      }

      const resolutionError = validateMeaningfulText(
        fix,
        'Resolution',
        20
      );

      if (resolutionError) {
        setError(resolutionError);
        return;
      }
    }

    const unchanged =
      status === investigation.status &&
      assignee === (investigation.assignedTo ?? '') &&
      cause === (investigation.rootCause ?? '') &&
      fix === (investigation.resolution ?? '');

    if (unchanged) {
      setError('No changes were made to the investigation.');
      return;
    }

    const confirmed = window.confirm(
      `Save changes to investigation INV-${investigation.id}?`
    );

    if (!confirmed) return;

    setSaving(true);

    try {
      await apiRequest(
        `/api/investigations/${investigation.id}`,
        {
          method: 'PATCH',
          body: JSON.stringify({
            status,
            assignedTo: assignee || null,
            rootCause: cause || null,
            resolution: fix || null,
            performedBy: actor,
          }),
        }
      );

      setSuccess('Investigation updated successfully.');

      try {
        await onUpdated();
      } catch {
        setError(
          'The update succeeded, but refreshing the case failed. ' +
          'Use Refresh Cases to reload the latest data.'
        );
      }
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Failed to update investigation'
      );
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="investigation-update">
      <h3>Manage Investigation</h3>

      <p className="investigation-update-description">
        Assign responsibility, record findings and update case status.
        Successful updates are recorded in the audit history.
      </p>

      <form onSubmit={(event) => void handleSubmit(event)}>
        <div className="investigation-update-grid">
          <label>
            Investigation Status
            <select
              value={status}
              onChange={(event) =>
                setStatus(event.target.value as Status)
              }
              disabled={saving}
            >
              <option value="OPEN">Open</option>
              <option value="IN_PROGRESS">In Progress</option>
              <option value="RESOLVED">Resolved</option>
            </select>
          </label>

          <label>
            Assigned To
            <input
              type="text"
              value={assignedTo}
              onChange={(event) =>
                setAssignedTo(event.target.value)
              }
              placeholder="Investigator name"
              maxLength={150}
              disabled={saving}
            />
          </label>

          <label className="investigation-update-wide">
            Root Cause
            <textarea
              value={rootCause}
              onChange={(event) =>
                setRootCause(event.target.value)
              }
              placeholder="Describe why the discrepancy occurred"
              rows={3}
              required={status === 'RESOLVED'}
              aria-required={status === 'RESOLVED'}
              disabled={saving}
            />
          </label>

          <label className="investigation-update-wide">
            Resolution
            <textarea
              value={resolution}
              onChange={(event) =>
                setResolution(event.target.value)
              }
              placeholder="Describe corrective action taken"
              rows={3}
              required={status === 'RESOLVED'}
              aria-required={status === 'RESOLVED'}
              disabled={saving}
            />
          </label>

          <label className="investigation-update-wide">
            Performed By *
            <input
              type="text"
              value={performedBy}
              onChange={(event) =>
                setPerformedBy(event.target.value)
              }
              placeholder="Your name for the audit trail"
              required
              maxLength={150}
              disabled={saving}
            />
          </label>
        </div>

        {status === 'RESOLVED' && (
          <p className="investigation-update-notice">
            To resolve an investigation, provide a meaningful root cause
            (minimum 15 characters) and corrective action
            (minimum 20 characters). Placeholder descriptions are not
            accepted.
          </p>
        )}

        <button
          type="submit"
          className="investigation-save-button"
          disabled={saving}
        >
          {saving ? 'Saving...' : 'Save Investigation Changes'}
        </button>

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
      </form>
    </section>
  );
}