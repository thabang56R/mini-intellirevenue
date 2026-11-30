# API examples (curl)

Run the application first. These are demonstration requests; the date for active seed configs is relative to your current date.

```bash
# Validate a price (the example uses a fixed historical date, suitable for validation demonstrations)
curl -s -X POST localhost:8080/api/prices/validate -H 'Content-Type: application/json' -d '{"product":"PERSONAL_LOAN","rate":0.015,"fee":10,"minFee":5,"maxFee":250,"regulatorCap":200,"effectiveDate":"2026-01-15","expiryDate":"2027-01-15","glCode":"400001","createdBy":"DEMO"}'

# Create a version with a non-conflicting date (edit dates to match your runtime)
curl -s -X POST localhost:8080/api/prices -H 'Content-Type: application/json' -d '{"product":"PERSONAL_LOAN","rate":0.015,"fee":10,"minFee":5,"maxFee":250,"regulatorCap":200,"effectiveDate":"2026-01-15","expiryDate":"2027-01-15","glCode":"400001","createdBy":"DEMO"}'

# List and look up prices
curl -s localhost:8080/api/prices
curl -s 'localhost:8080/api/prices/PERSONAL_LOAN?date=2026-01-15'

# Revise price (replace 1 with a real ID, use an effective date not already active)
curl -s -X PUT localhost:8080/api/prices/1 -H 'Content-Type: application/json' -d '{"product":"PERSONAL_LOAN","rate":0.02,"fee":12,"minFee":5,"maxFee":250,"regulatorCap":200,"effectiveDate":"2026-12-01","expiryDate":"2027-12-01","glCode":"400001","createdBy":"DEMO"}'

# Calculate expected fee, optionally store actual fee
curl -s -X POST localhost:8080/api/pricing/calculate -H 'Content-Type: application/json' -d '{"customerId":"DEMO001","product":"PERSONAL_LOAN","amount":1000,"transactionDate":"2026-11-27","actualCharged":25}'

# Recompute and inspect results
curl -s -X POST localhost:8080/api/recompute/run
curl -s localhost:8080/api/recompute/results
curl -s localhost:8080/api/recompute/summary

# Simulated GL completeness
curl -s localhost:8080/api/gl/check

# Training data
curl -s localhost:8080/api/ml/data
curl -s -X POST localhost:8080/api/ml/data -H 'Content-Type: application/json' -d '{"customerId":"SYNNEW","product":"PERSONAL_LOAN","priceCharged":175,"income":25000,"age":38,"creditScore":640,"transactionCount":5,"didLeave":false}'

# Train then inspect model
curl -s -X POST 'localhost:8080/api/ml/train?product=PERSONAL_LOAN'
curl -s 'localhost:8080/api/ml/model?product=PERSONAL_LOAN'

# Model-implied churn elasticity
curl -s -X POST localhost:8080/api/ml/elasticity -H 'Content-Type: application/json' -d '{"product":"PERSONAL_LOAN"}'

# Find optimal candidate fee
curl -s -X POST localhost:8080/api/ml/optimal-price -H 'Content-Type: application/json' -d '{"product":"PERSONAL_LOAN"}'

# Live what-if scenario
curl -s -X POST localhost:8080/api/ml/what-if -H 'Content-Type: application/json' -d '{"product":"PERSONAL_LOAN","newPrice":175}'
```

**Note:** historical dates in example requests may conflict with seeded versions or lie outside the active period. The API correctly rejects invalid or duplicate configurations. Use an appropriate non-conflicting effective date within 30 days of the current date for successful creation.
