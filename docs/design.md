# Accounting

## Goal

Keep journals balanced through duplicate corrections.

## Decision

Validate balanced multi-leg journal entries independently per currency, reject conflicting transaction IDs and deduplicate exact replays. Reversals reference one original posting and derive offsetting legs without accepting a replacement amount. All integer arithmetic detects overflow.

## Constraints

The endpoint folds an ordered event history in memory. Monetary values are signed integer minor units. It does not execute payments or store customer data. Each original posting can be reversed once.

## Verification

Check per-currency balance, duplicate transactions and reversals. Verify the resulting journal through the HTTP endpoint. Run [the checks](../src/test/java/dev/ranaut/EngineTest.java) with `bash verify.sh`. The optional `bash benchmark.sh` measures the full verification cycle, including tool startup and compilation where applicable.
