# Mini-IntelliRevenue FULL

**Educational portfolio project, not affiliated with any bank or employer. All customer records, tariffs, GL codes and regulatory caps are synthetic examples.**

A Java 17 / Spring Boot 3 monolith for financial fee configuration, charging, revenue assurance, GL checks, and an explainable logistic-regression pricing simulator.

## Why it exists

Incorrect transaction fees can lead to undercharges, overcharges, and reconciliation exceptions. Phase 1 calculates expected charges, compares them to simulated actual charges and identifies exceptions. Phase 2 trains a transparent churn classifier and simulates candidate fee profitability. Neither phase constitutes production-ready financial advice or regulatory compliance.

## Architecture

```text
HTML / Chart.js dashboard
         |
 REST Controllers (JSON)
         |
  Service layer ---------------- ML (plain Java logistic regression)
         |
Spring Data JPA repositories
         |
 PostgreSQL (production profile) / H2 (local)
```

## Run

Install JDK 17 and Maven 3.9+.

```bash
mvn test
mvn spring-boot:run
```

Open http://localhost:8080/dashboard . The dashboard loads real API data; press **Train Model** for each product.

PostgreSQL:

```bash
createdb mini_intellirevenue
DB_URL=jdbc:postgresql://localhost:5432/mini_intellirevenue DB_USER=postgres DB_PASSWORD=postgres mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

The demo seeds **20 historical + 3 current configurations**, 100 charges (5 deliberate undercharges, 2 unpriced expired-date transactions), and 1000 synthetic ML observations. Three invalid price fixtures are documented in `seed-invalid-prices.sql` and intentionally rejected/not inserted. Java seeding avoids database-dialect-specific identity SQL.

## Phase 1

The price formula is `min(max(amount × rate + fee, minFee), maxFee, regulatorCap)`, rounded to two decimal places. Pricing uses `BigDecimal`. The application detects deliberate discrepancies by comparing recalculated expected charges with actual charges.

**Important limits:** the GL check aggregates charge records to simulate a ledger, not an independent bank GL feed. A real implementation must ingest and reconcile separate ledger entries. A negative gap is an overcharge, not revenue leakage; the demo reports signed differences. Regulatory caps are **illustrative configuration values**, not verified South African legal limits. Actual product pricing would need more specific legal and commercial rules.

Price revisions preserve prior rows. This demo deactivates the old row but retains its history for historical-date lookup. Overlapping valid periods and multiple concurrently active future prices require stricter governance in a production design.

## Phase 2

A plain-Java logistic regression trains with 1000 gradient-descent iterations and learning rate 0.01. Four standardised inputs: price, income, credit score and age. An 80/20 train/test split uses a fixed random seed. Metrics are computed on held-out data; **accuracy is not guaranteed to be 82%**. Coefficients are inspectable; `w1` represents the effect of a one-standard-deviation increase in fee holding other features fixed.

Model results are *associations* from synthetic data, not causal evidence. The demo uses a fee grid R100–R250, assumed cost per customer and a reference current fee of R150. Predicted profit is `sum(1 - churnProbability) × (fee - unitCost)`. No loan principal economics, funding cost, defaults, tax, fair treatment or real banking caps are modelled. Churn response is not identical to economic demand elasticity. Model validation, bias assessment, approvals and legal checks are necessary before production use.

## API quick reference

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/prices` | Create version |
| GET | `/api/prices` | Current active configurations |
| GET | `/api/prices/PERSONAL_LOAN?date=2026-01-15` | Historical effective price |
| PUT | `/api/prices/{id}` | Revise (new row) |
| POST | `/api/prices/validate` | Six validation rules |
| POST | `/api/pricing/calculate` | Expected fee and charge record |
| POST | `/api/recompute/run` | Recompute all charges |
| GET | `/api/recompute/results` | Leak records |
| GET | `/api/recompute/summary` | Leak aggregates |
| GET | `/api/gl/check` | Simulated GL completeness |
| GET | `/api/ml/data` | Training observations |
| POST | `/api/ml/data` | Add observation |
| POST | `/api/ml/train?product=PERSONAL_LOAN` | Train and evaluate |
| GET | `/api/ml/model?product=PERSONAL_LOAN` | Inspect coefficients |
| POST | `/api/ml/elasticity` | Model-implied sensitivity |
| POST | `/api/ml/optimal-price` | Fee grid optimisation |
| POST | `/api/ml/what-if` | Live fee simulation |

See `API_EXAMPLES.md` for runnable curl commands.

## Demonstration results

Run `POST /api/recompute/run`, then inspect `GET /api/recompute/summary`. The intended seeded dataset has five R3 undercharges (R15 net leakage) and two transactions without a matching effective price; verify these results against the running application. Train models to obtain **actual measured** held-out accuracy and optimal fee per product; do not claim a fixed accuracy or price before running.

## Test coverage

JUnit 5 and Mockito cover the six validation rules (pass and fail), minimum/maximum/cap calculations, sigmoid and coefficient learning. This is an educational baseline; further integration, concurrency, security and performance testing would be necessary for a real bank.

## Ethical portfolio use

Do not reuse proprietary IntelliRevenue code, client data, architecture diagrams or confidential bank-specific fee schedules. Do not present synthetic model results as real bank revenue or claim a model is regulator-approved.
