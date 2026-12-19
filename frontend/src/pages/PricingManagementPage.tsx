import PricingValidation from '../components/PricingValidation';
import PricingSimulator from '../components/PricingSimulator';
import { useCallback, useEffect, useMemo, useState } from 'react';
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
  createdBy: string | null;
  createdAt: string | null;
  versionNumber: number;
}

const currency = new Intl.NumberFormat('en-ZA', {
  style: 'currency',
  currency: 'ZAR',
});

const percent = new Intl.NumberFormat('en-ZA', {
  style: 'percent',
  minimumFractionDigits: 2,
  maximumFractionDigits: 4,
});

function formatProduct(value: string) {
  return value.replace(/_/g, ' ');
}

export default function PricingManagementPage() {
  const [prices, setPrices] = useState<PriceConfig[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState('');
  const [selectedProduct, setSelectedProduct] = useState('ALL');
  const [selectedPrice, setSelectedPrice] =
    useState<PriceConfig | null>(null);
  const [refreshKey, setRefreshKey] = useState(0);

  const refresh = useCallback(() => {
    setRefreshKey((value) => value + 1);
  }, []);

  useEffect(() => {
    let cancelled = false;

    async function loadPrices() {
      setLoading(true);
      setError(null);

      try {
        const result = await apiRequest<PriceConfig[]>('/api/prices');

        if (!cancelled) {
          setPrices(result);
          setSelectedPrice((previous) =>
            result.find((item) => item.id === previous?.id) ?? null
          );
        }
      } catch (err) {
        if (!cancelled) {
          setPrices([]);
          setSelectedPrice(null);
          setError(
            err instanceof Error
              ? err.message
              : 'Unable to retrieve pricing configurations.'
          );
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    void loadPrices();

    return () => {
      cancelled = true;
    };
  }, [refreshKey]);

  const products = useMemo(
    () => Array.from(new Set(prices.map((item) => item.product))).sort(),
    [prices]
  );

  const filtered = useMemo(() => {
    const query = search.trim().toLowerCase();

    return prices.filter((item) => {
      const matchesProduct =
        selectedProduct === 'ALL' ||
        item.product === selectedProduct;

      const searchable = [
        item.product,
        item.glCode,
        item.id,
        item.versionNumber,
      ].join(' ').toLowerCase();

      return matchesProduct && searchable.includes(query);
    });
  }, [prices, search, selectedProduct]);

  return (
    <div className="pricing-page">
      <header className="topbar">
        <div>
          <div className="eyebrow">WORKSPACE / PRICING</div>
          <h1>Pricing Management</h1>
          <p className="subtitle">
            Review active banking pricing rules, limits and versions.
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
          <strong>Unable to retrieve pricing configurations</strong>
          <p>{error}</p>
        </div>
      )}

      {loading && (
        <div className="loading-panel" role="status">
          Loading active pricing configurations...
        </div>
      )}

      {!error && !loading && (
        <>
          <section className="metrics-grid">
            <article className="metric-card">
              <p className="metric-label">Active Configurations</p>
              <strong className="metric-value">{prices.length}</strong>
              <p className="metric-detail">Returned by pricing API</p>
            </article>

            <article className="metric-card success">
              <p className="metric-label">Banking Products</p>
              <strong className="metric-value">{products.length}</strong>
              <p className="metric-detail">Distinct configured products</p>
            </article>

            <article className="metric-card">
              <p className="metric-label">Latest Version</p>
              <strong className="metric-value">
                {prices.length
                  ? Math.max(...prices.map((item) => item.versionNumber))
                  : '—'}
              </strong>
              <p className="metric-detail">
                Highest version among active configurations
              </p>
            </article>
          </section>

          <section className="panel exceptions-panel">
            <div className="panel-heading">
              <div>
                <h2>Active Pricing Configurations</h2>
                <p>
                  Rates, fees, regulatory caps and effective periods
                </p>
              </div>
              <span className="count-pill">
                {filtered.length} configurations
              </span>
            </div>

            <div className="ra-filters">
              <input
                aria-label="Search pricing configurations"
                placeholder="Search product, GL code or version..."
                value={search}
                onChange={(event) => setSearch(event.target.value)}
              />

              <select
                aria-label="Filter pricing product"
                value={selectedProduct}
                onChange={(event) =>
                  setSelectedProduct(event.target.value)
                }
              >
                <option value="ALL">All products</option>
                {products.map((product) => (
                  <option key={product} value={product}>
                    {formatProduct(product)}
                  </option>
                ))}
              </select>
            </div>

            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Product</th>
                    <th>Rate</th>
                    <th>Fixed Fee</th>
                    <th>Min Fee</th>
                    <th>Max Fee</th>
                    <th>Regulatory Cap</th>
                    <th>GL Code</th>
                    <th>Version</th>
                    <th>Action</th>
                  </tr>
                </thead>

                <tbody>
                  {filtered.length === 0 ? (
                    <tr>
                      <td colSpan={9} className="empty-state">
                        No matching pricing configurations.
                      </td>
                    </tr>
                  ) : (
                    filtered.map((item) => (
                      <tr key={item.id}>
                        <td>{formatProduct(item.product)}</td>
                        <td>{percent.format(item.rate)}</td>
                        <td>{currency.format(item.fee)}</td>
                        <td>{currency.format(item.minFee)}</td>
                        <td>{currency.format(item.maxFee)}</td>
                        <td>{currency.format(item.regulatorCap)}</td>
                        <td>{item.glCode}</td>
                        <td>v{item.versionNumber}</td>
                        <td>
                          <button
                            className="table-action"
                            onClick={() => setSelectedPrice(item)}
                          >
                            View details
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </section>

          <PricingSimulator prices={prices} />
          <PricingValidation prices={prices} />

          {selectedPrice && (
            <section className="panel pricing-details">
              <div className="panel-heading">
                <div>
                  <h2>
                    {formatProduct(selectedPrice.product)} — Pricing Details
                  </h2>
                  <p>Configuration #{selectedPrice.id}</p>
                </div>
                <button
                  className="table-action"
                  onClick={() => setSelectedPrice(null)}
                >
                  Close
                </button>
              </div>

              <div className="pricing-details-grid">
                <div><span>Interest / Fee Rate</span>
                  <strong>{percent.format(selectedPrice.rate)}</strong>
                </div>
                <div><span>Fixed Fee</span>
                  <strong>{currency.format(selectedPrice.fee)}</strong>
                </div>
                <div><span>Minimum Fee</span>
                  <strong>{currency.format(selectedPrice.minFee)}</strong>
                </div>
                <div><span>Maximum Fee</span>
                  <strong>{currency.format(selectedPrice.maxFee)}</strong>
                </div>
                <div><span>Regulatory Cap</span>
                  <strong>{currency.format(selectedPrice.regulatorCap)}</strong>
                </div>
                <div><span>GL Code</span>
                  <strong>{selectedPrice.glCode}</strong>
                </div>
                <div><span>Effective Date</span>
                  <strong>{selectedPrice.effectiveDate}</strong>
                </div>
                <div><span>Expiry Date</span>
                  <strong>{selectedPrice.expiryDate}</strong>
                </div>
                <div><span>Version</span>
                  <strong>v{selectedPrice.versionNumber}</strong>
                </div>
                <div><span>Status</span>
                  <strong>
                    {selectedPrice.isActive ? 'Active' : 'Inactive'}
                  </strong>
                </div>
                <div><span>Created By</span>
                  <strong>{selectedPrice.createdBy ?? '—'}</strong>
                </div>
                <div><span>Created At</span>
                  <strong>{selectedPrice.createdAt ?? '—'}</strong>
                </div>
              </div>
            </section>
          )}
        </>
      )}
    </div>
  );
}