import { useEffect, useState } from 'react';
import { mlApi } from '../services/ml';
import type {
  MlProduct,
  MlModelSnapshot,
  OptimalPriceResponse,
  ElasticityResponse,
  WhatIfResponse,
} from '../types/ml';

const products: MlProduct[] = [
  'PERSONAL_LOAN',
  'CREDIT_CARD',
  'SAVINGS',
];

const money = new Intl.NumberFormat('en-ZA', {
  style: 'currency',
  currency: 'ZAR',
});

function percent(value: number) {
  return `${(value * 100).toFixed(2)}%`;
}

function formatProduct(value: string) {
  return value.replace(/_/g, ' ');
}

function errorMessage(error: unknown) {
  return error instanceof Error ? error.message : 'Request failed';
}

export default function MlOptimisationPage() {
  const [product, setProduct] = useState<MlProduct>('PERSONAL_LOAN');
  const [model, setModel] = useState<MlModelSnapshot | null>(null);
  const [optimal, setOptimal] = useState<OptimalPriceResponse | null>(null);
  const [elasticity, setElasticity] = useState<ElasticityResponse | null>(null);
  const [scenario, setScenario] = useState<WhatIfResponse | null>(null);
  const [newPrice, setNewPrice] = useState('175');
  const [loading, setLoading] = useState(true);
  const [simulating, setSimulating] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [scenarioError, setScenarioError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;

    async function load() {
      setLoading(true);
      setError(null);
      setModel(null);
      setOptimal(null);
      setElasticity(null);
      setScenario(null);
      setScenarioError(null);

      try {
        const [modelResult, optimalResult, elasticityResult] =
          await Promise.all([
            mlApi.getModel(product),
            mlApi.getOptimalPrice(product),
            mlApi.getElasticity(product),
          ]);

        if (!cancelled) {
          setModel(modelResult);
          setOptimal(optimalResult);
          setElasticity(elasticityResult);
        }
      } catch (err) {
        if (!cancelled) setError(errorMessage(err));
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    void load();

    return () => {
      cancelled = true;
    };
  }, [product]);

  async function simulate(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();

    const price = Number(newPrice);

    if (!newPrice.trim() || !Number.isFinite(price) || price < 0) {
      setScenarioError('Enter a valid nonnegative price.');
      return;
    }

    setSimulating(true);
    setScenarioError(null);
    setScenario(null);

    try {
      const result = await mlApi.getWhatIf(product, price);
      setScenario(result);
    } catch (err) {
      setScenarioError(errorMessage(err));
    } finally {
      setSimulating(false);
    }
  }

  return (
    <div className="ml-page">
      <header className="topbar">
        <div>
          <div className="eyebrow">PRICING INTELLIGENCE / MACHINE LEARNING</div>
          <h1>ML Price Optimisation</h1>
          <p className="subtitle">
            Explore modelled customer churn, fee profitability and
            price recommendations.
          </p>
        </div>
      </header>

      <section className="panel ml-control-panel">
        <div className="panel-heading">
          <div>
            <h2>Product Analysis</h2>
            <p>Select a banking product to load its trained model.</p>
          </div>
        </div>

        <label htmlFor="ml-product">Banking product</label>
        <select
          id="ml-product"
          value={product}
          onChange={(event) =>
            setProduct(event.target.value as MlProduct)
          }
        >
          {products.map((item) => (
            <option key={item} value={item}>
              {formatProduct(item)}
            </option>
          ))}
        </select>
      </section>

      {loading && (
        <section className="panel" role="status">
          Loading ML model and price analysis...
        </section>
      )}

      {error && !loading && (
        <section className="panel" role="alert">
          <h2>Model analysis unavailable</h2>
          <p>{error}</p>
          <p>
            This product may not have a trained model yet.
            Model training must be performed separately.
          </p>
        </section>
      )}

      {!loading && model && optimal && elasticity && (
        <>
          <section className="ml-metrics">
            <article className="metric-card">
              <p className="metric-label">Model Accuracy</p>
              <strong className="metric-value">
                {percent(model.accuracy)}
              </strong>
              <p className="metric-detail">
                {model.testCount} test observations
              </p>
            </article>

            <article className="metric-card success">
              <p className="metric-label">Recommended Price</p>
              <strong className="metric-value">
                {money.format(optimal.optimalPrice)}
              </strong>
              <p className="metric-detail">
                {optimal.recommendation.replace(/_/g, ' ')}
              </p>
            </article>

            <article className="metric-card">
              <p className="metric-label">Modelled Profit Change</p>
              <strong className="metric-value">
                {money.format(optimal.profitIncrease)}
              </strong>
              <p className="metric-detail">
                Compared with the R150 reference fee
              </p>
            </article>

            <article className="metric-card">
              <p className="metric-label">Training Observations</p>
              <strong className="metric-value">
                {model.trainingCount}
              </strong>
              <p className="metric-detail">
                Precision {percent(model.precision)} ·
                Recall {percent(model.recall)}
              </p>
            </article>
          </section>

          <section className="panel">
            <div className="panel-heading">
              <div>
                <h2>Price Optimisation Curve</h2>
                <p>
                  Modelled profit and churn across candidate fees.
                </p>
              </div>
            </div>

            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Candidate Fee</th>
                    <th>Predicted Churn</th>
                    <th>Expected Profit</th>
                    <th>Customers Remaining</th>
                  </tr>
                </thead>
                <tbody>
                  {optimal.curve.map((point) => (
                    <tr key={point.price}>
                      <td>{money.format(point.price)}</td>
                      <td>{percent(point.churn)}</td>
                      <td>{money.format(point.profit)}</td>
                      <td>{point.customersRemaining}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>

          <section className="panel">
            <div className="panel-heading">
              <div>
                <h2>Price Sensitivity</h2>
                <p>{elasticity.interpretation}</p>
              </div>
            </div>
            <p>
              Modelled churn elasticity:
              <strong> {elasticity.elasticity.toFixed(4)}</strong>
            </p>
            <p>
              Classification: {elasticity.classification}
            </p>
          </section>

          <section className="panel">
            <div className="panel-heading">
              <div>
                <h2>What-If Price Simulator</h2>
                <p>
                  Test an alternative fee against the R150
                  reference scenario.
                </p>
              </div>
            </div>

            <form onSubmit={(event) => void simulate(event)}>
              <label htmlFor="ml-price">Proposed fee (ZAR)</label>
              <input
                id="ml-price"
                type="number"
                min="0"
                step="0.01"
                required
                value={newPrice}
                onChange={(event) => setNewPrice(event.target.value)}
              />
              <button
                type="submit"
                className="table-action"
                disabled={simulating}
              >
                {simulating ? 'Calculating...' : 'Run Simulation'}
              </button>
            </form>

            {scenarioError && (
              <p role="alert">{scenarioError}</p>
            )}

            {scenario && (
              <div className="ml-scenario-results" aria-live="polite">
                <h3>Simulation Results</h3>
                <p>Proposed fee: {money.format(scenario.newPrice)}</p>
                <p>Predicted churn: {percent(scenario.predictedChurn)}</p>
                <p>Expected profit: {money.format(scenario.predictedProfit)}</p>
                <p>Profit change: {money.format(scenario.profitChange)}</p>
                <p>Customers remaining: {scenario.customersRemaining}</p>
                <p>Recommendation: {scenario.recommendation}</p>
              </div>
            )}
          </section>

          <p className="ml-disclaimer">
            Illustrative commercial fee optimisation only.
            Predictions are model estimates, not guaranteed outcomes.
            Results do not represent causal demand elasticity or
            regulatory approval.
          </p>
        </>
      )}
    </div>
  );
}
