import { useMemo, useState } from 'react';
import Decimal from 'decimal.js';

export interface SimulatorPriceConfig {
  id: number;
  product: string;
  rate: number;
  fee: number;
  minFee: number;
  maxFee: number;
  regulatorCap: number;
  effectiveDate: string;
  expiryDate: string;
}

interface Props {
  prices: SimulatorPriceConfig[];
}

const money = new Intl.NumberFormat('en-ZA', {
  style: 'currency',
  currency: 'ZAR',
});

function formatMoney(value: Decimal) {
  return money.format(value.toNumber());
}

export default function PricingSimulator({ prices }: Props) {
  const [productId, setProductId] = useState('');
  const [amount, setAmount] = useState('1000');
  const [transactionDate, setTransactionDate] = useState(
    new Date().toLocaleDateString('en-CA')
  );

  const selected = prices.find(
    (item) => String(item.id) === productId
  ) ?? prices[0];

  const calculation = useMemo(() => {
    if (!selected) return null;

    if (!/^\d+(\.\d{1,2})?$/.test(amount)) {
      return null;
    }

    const input = new Decimal(amount);
    const percentageFee = input.mul(selected.rate);
    const fixedFee = new Decimal(selected.fee);
    const rawCharge = percentageFee.add(fixedFee);

    const afterMinimum = Decimal.max(
      rawCharge,
      new Decimal(selected.minFee)
    );

    const afterMaximum = Decimal.min(
      afterMinimum,
      new Decimal(selected.maxFee)
    );

    const afterRegulatoryCap = Decimal.min(
      afterMaximum,
      new Decimal(selected.regulatorCap)
    );

    const expectedCharge = afterRegulatoryCap.toDecimalPlaces(
      2,
      Decimal.ROUND_HALF_UP
    );

    return {
      input,
      percentageFee,
      fixedFee,
      rawCharge,
      afterMinimum,
      afterMaximum,
      expectedCharge,
    };
  }, [amount, selected]);

  if (!selected) {
    return null;
  }

  const dateValid =
    transactionDate >= selected.effectiveDate &&
    transactionDate <= selected.expiryDate;

  return (
    <section className="panel pricing-simulator">
      <div className="panel-heading">
        <div>
          <h2>Pricing Calculation Simulator</h2>
          <p>
            Preview expected charges without saving transactions
          </p>
        </div>
        <span className="count-pill">Read-only</span>
      </div>

      <div className="simulator-inputs">
        <label>
          Banking product
          <select
            value={selected.id}
            onChange={(event) => setProductId(event.target.value)}
          >
            {prices.map((price) => (
              <option key={price.id} value={price.id}>
                {price.product.replace(/_/g, ' ')}
              </option>
            ))}
          </select>
        </label>

        <label>
          Transaction amount (ZAR)
          <input
            type="text"
            inputMode="decimal"
            value={amount}
            onChange={(event) => setAmount(event.target.value)}
            placeholder="1000.00"
          />
        </label>

        <label>
          Transaction date
          <input
            type="date"
            value={transactionDate}
            onChange={(event) =>
              setTransactionDate(event.target.value)
            }
          />
        </label>
      </div>

      {!dateValid && (
        <div className="simulator-warning" role="alert">
          The selected configuration is not effective on this date.
          Its valid period is {selected.effectiveDate} to{' '}
          {selected.expiryDate}.
        </div>
      )}

      {!calculation && (
        <div className="simulator-warning" role="alert">
          Enter a nonnegative amount with no more than two
          decimal places.
        </div>
      )}

      {calculation && dateValid && (
        <div className="simulator-results">
          <div className="simulator-line">
            <span>Transaction amount</span>
            <strong>{formatMoney(calculation.input)}</strong>
          </div>

          <div className="simulator-line">
            <span>
              Percentage fee ({new Decimal(selected.rate).mul(100).toString()}%)
            </span>
            <strong>
              {formatMoney(calculation.percentageFee)}
            </strong>
          </div>

          <div className="simulator-line">
            <span>Fixed fee</span>
            <strong>{formatMoney(calculation.fixedFee)}</strong>
          </div>

          <div className="simulator-line">
            <span>Raw calculated charge</span>
            <strong>{formatMoney(calculation.rawCharge)}</strong>
          </div>

          <div className="simulator-line">
            <span>After minimum fee</span>
            <strong>{formatMoney(calculation.afterMinimum)}</strong>
          </div>

          <div className="simulator-line">
            <span>After maximum fee</span>
            <strong>{formatMoney(calculation.afterMaximum)}</strong>
          </div>

          <div className="simulator-line">
            <span>Regulatory cap</span>
            <strong>{money.format(selected.regulatorCap)}</strong>
          </div>

          <div className="simulator-total">
            <span>Expected Charge</span>
            <strong>
              {formatMoney(calculation.expectedCharge)}
            </strong>
          </div>

          <p className="simulator-note">
            Calculated locally using the selected active pricing
            configuration. No transaction has been saved.
          </p>
        </div>
      )}
    </section>
  );
}