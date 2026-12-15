# Contributing

Run `bash verify.sh` before proposing changes. Include a minimal reproducer for each behavioral fix. Update [src/test/java/dev/ranaut/EngineTest.java](src/test/java/dev/ranaut/EngineTest.java) and describe the effect on memory use and running time.

The endpoint folds an ordered event history in memory. Monetary values are signed integer minor units. It does not execute payments or store customer data. Each original posting can be reversed once.
