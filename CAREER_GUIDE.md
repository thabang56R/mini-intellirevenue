# Portfolio CV and interview guide

Use these bullets **only after you have implemented, run, tested, and verified the corresponding feature**. Do not claim this independent project was deployed at TNG or used by a real bank.

## Pricing Analyst — five CV bullets

1. Developed an independent South African banking fee-pricing demonstration covering configurable tariffs, minimum/maximum fees, effective dates and illustrative pricing caps.
2. Analysed simulated pricing variances and identified undercharged transactions using expected-versus-actual fee comparisons.
3. Designed a pricing scenario simulator to compare customer churn and modelled profit across alternative fee levels.
4. Built product-level revenue summaries and GL-code variance reports using synthetic financial records.
5. Documented pricing assumptions, model limitations and controls for reproducible commercial analysis.

## Pricing Engineer — five CV bullets

1. Engineered a layered Java 17 / Spring Boot 3 REST application implementing fee calculation and revenue assurance workflows.
2. Used Spring Data JPA, PostgreSQL-compatible persistence and immutable pricing-version history to support effective-date pricing.
3. Implemented `BigDecimal`-based monetary calculations, fee caps, input validation and exception handling.
4. Developed recomputation services that compare billed charges against expected tariff calculations and generate discrepancy records.
5. Added JUnit 5 and Mockito tests for validation, pricing boundaries and core calculation correctness.

## Pricing Data Scientist / ML — five CV bullets

1. **Built Logistic Regression ML model** from scratch in plain Java to predict synthetic customer churn from fee, income, credit score and age.
2. Implemented feature standardisation, sigmoid probabilities and batch gradient descent without an external ML library.
3. Evaluated the classifier on held-out synthetic observations using accuracy, precision, recall and a confusion matrix.
4. Interpreted standardised logistic-regression coefficients and calculated model-implied churn sensitivity across candidate fee levels.
5. Built an explainable fee optimisation and what-if simulator that compares modelled retention and expected contribution profit.

## 60-second interview pitch: Pricing Analyst

"I have a Mathematics and Computer Science background and experience validating pricing and revenue calculations. I built Mini-IntelliRevenue as an independent portfolio project to demonstrate how fees are configured, calculated and checked. It supports effective-date pricing, minimum and maximum fees, synthetic regulatory caps, and revenue assurance checks. I deliberately inserted five undercharges and two transactions with no valid tariff to test whether the system could identify them. I also built a pricing scenario tool to compare potential customer churn and profit at different fees. The model results are simulated, not bank outcomes, and I can explain each pricing assumption. This project shows how I approach pricing accuracy, data quality and commercial analysis."

## 60-second interview pitch: Pricing Engineer

"I built a Java 17 Spring Boot monolith with REST controllers, services, JPA repositories and PostgreSQL-compatible persistence. The pricing engine uses BigDecimal for fee calculations, validates configurations before saving, preserves historical price versions and selects a tariff by transaction date. The assurance service independently recomputes expected fees and compares them with actual charges. I added unit tests for fee boundaries, regulator-cap configuration and the six validation rules. My goal was to demonstrate not just that I can test pricing systems, but that I understand how to implement them with clear separation of concerns and auditable calculations."

## 60-second interview pitch: Pricing Data Scientist

"I implemented logistic regression from scratch in Java rather than using a black-box library. The model takes fee, income, credit score and age as inputs, standardises them, and learns coefficients by gradient descent. The sigmoid converts a weighted sum into a probability of customer churn. I split the synthetic data into training and held-out test sets, then report accuracy and a confusion matrix. I expose the price coefficient so reviewers can inspect its direction and size. The what-if simulator changes the fee and recomputes predicted churn and contribution profit. I emphasise that explainability is necessary but not sufficient for regulatory approval, and that synthetic-data associations do not prove causal price effects."

## Explain logistic regression to a regulator

"The model has five transparent coefficients: one intercept and one each for price, income, credit score and age. Each standardised input is multiplied by its coefficient. Their sum passes through the sigmoid function, producing a probability between zero and one. A positive price coefficient indicates higher predicted churn when the other inputs are held fixed. We can inspect every coefficient and test model behaviour. But before a real deployment, we would validate data representativeness, stability, calibration, bias, consumer outcomes, lawful use of personal data and model governance. The demo is not regulator-approved."
