import { useState } from 'react';
import { apiRequest } from '../services/api';

interface PriceConfig {
  id: number;
  product: string;
  rate: number;
  fee: number;
  minFee: number;
  maxFee: number;
  regulatorCap: number;
  effectiveDate: string;
  expiryDate: string;
  glCode: string;
  isActive: boolean;
}

interface RuleResult {
  ruleName: string;
  result: 'PASS' | 'FAIL';
  reason: string;
}

interface Props {
  prices: PriceConfig[];
}

type FormFields = {
  product: string;
  rate: string;
  fee: string;
  minFee: string;
  maxFee: string;
  regulatorCap: string;
  effectiveDate: string;
  expiryDate: string;
  glCode: string;
};

const initialFields: FormFields = {
  product: '',
  rate: '0.015',
  fee: '10',
  minFee: '5',
  maxFee: '250',
  regulatorCap: '200',
  effectiveDate: '',
  expiryDate: '',
  glCode: '400001',
};

const fieldLabels: Record<keyof FormFields, string> = {
  product: 'Banking Product',
  rate: 'Rate (decimal, e.g. 0.015)',
  fee: 'Fixed Fee (ZAR)',
  minFee: 'Minimum Fee (ZAR)',
  maxFee: 'Maximum Fee (ZAR)',
  regulatorCap: 'Regulatory Cap (ZAR)',
  effectiveDate: 'Effective Date',
  expiryDate: 'Expiry Date',
  glCode: 'GL Code',
};

const numericFields = new Set([
  'rate', 'fee', 'minFee', 'maxFee', 'regulatorCap',
]);

export default function PricingValidation({ prices }: Props) {
  const [fields, setFields] = useState<FormFields>(initialFields);
  const [results, setResults] = useState<RuleResult[] | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  function update(key: keyof FormFields, value: string) {
    setFields((previous) => ({ ...previous, [key]: value }));
    setResults(null);
    setError(null);
  }

  function loadConfiguration(id: string) {
    const selected = prices.find((item) => String(item.id) === id);
    if (!selected) return;

    setFields({
      product: selected.product,
      rate: String(selected.rate),
      fee: String(selected.fee),
      minFee: String(selected.minFee),
      maxFee: String(selected.maxFee),
      regulatorCap: String(selected.regulatorCap),
      effectiveDate: selected.effectiveDate,
      expiryDate: selected.expiryDate,
      glCode: selected.glCode,
    });

    setResults(null);
    setError(null);
  }

  async function validate(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setError(null);
    setResults(null);

    try {
      const payload = {
        ...fields,
        rate: Number(fields.rate),
        fee: Number(fields.fee),
        minFee: Number(fields.minFee),
        maxFee: Number(fields.maxFee),
        regulatorCap: Number(fields.regulatorCap),
        isActive: true,
      };

      const response = await apiRequest<RuleResult[]>(
        '/api/prices/validate',
        {
          method: 'POST',
          body: JSON.stringify(payload),
        }
      );

      setResults(response);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Validation failed'
      );
    } finally {
      setLoading(false);
    }
  }

  const passed = results?.filter((rule) => rule.result === 'PASS').length ?? 0;
  const failed = results?.filter((rule) => rule.result === 'FAIL').length ?? 0;

  return (
    <section className="panel pricing-validation">
      <div className="panel-heading">
        <div>
          <h2>Pricing Rule Validation</h2>
          <p>Validate proposed configurations using Spring Boot rules</p>
        </div>
        <span className="count-pill">No database writes</span>
      </div>

      <div className="validation-help">
        Load an existing configuration or enter a proposed rule.
        Existing active configurations may fail NO_DUPLICATE.
      </div>

      <label className="validation-loader">
        Load existing configuration
        <select
          defaultValue=""
          onChange={(event) => loadConfiguration(event.target.value)}
        >
          <option value="">Choose a configuration...</option>
          {prices.map((price) => (
            <option key={price.id} value={price.id}>
              {price.product.replace(/_/g, ' ')} — v{price.id}
            </option>
          ))}
        </select>
      </label>

      <form onSubmit={(event) => void validate(event)}>
        <div className="validation-grid">
          {(Object.keys(fieldLabels) as (keyof FormFields)[]).map(
            (key) => (
              <label key={key}>
                {fieldLabels[key]}

                {key === 'product' ? (
                  <select
                    value={fields.product}
                    onChange={(event) =>
                      update(key, event.target.value)
                    }
                    required
                  >
                    <option value="">Select product</option>
                    {Array.from(
                      new Set(prices.map((item) => item.product))
                    ).map((product) => (
                      <option key={product} value={product}>
                        {product.replace(/_/g, ' ')}
                      </option>
                    ))}
                  </select>
                ) : (
                  <input
                    type={
                      key === 'effectiveDate' || key === 'expiryDate'
                        ? 'date'
                        : 'text'
                    }
                    inputMode={
                      numericFields.has(key) ? 'decimal' : undefined
                    }
                    value={fields[key]}
                    onChange={(event) =>
                      update(key, event.target.value)
                    }
                    required
                  />
                )}
              </label>
            )
          )}
        </div>

        <button
          className="validation-submit"
          type="submit"
          disabled={loading}
        >
          {loading ? 'Validating...' : 'Validate Pricing Rules'}
        </button>
      </form>

      {error && (
        <div className="simulator-warning" role="alert">
          {error}
        </div>
      )}

      {results && (
        <div className="validation-results">
          <h3>Validation Results</h3>
          <p>{passed} passed · {failed} failed</p>

          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>Rule</th>
                  <th>Result</th>
                  <th>Reason</th>
                </tr>
              </thead>
              <tbody>
                {results.map((rule) => (
                  <tr key={rule.ruleName}>
                    <td>{rule.ruleName}</td>
                    <td>
                      <span
                        className={
                          rule.result === 'PASS'
                            ? 'validation-pass'
                            : 'validation-fail'
                        }
                      >
                        {rule.result}
                      </span>
                    </td>
                    <td>{rule.reason}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </section>
  );
}