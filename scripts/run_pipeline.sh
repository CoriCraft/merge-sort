#!/usr/bin/env bash
set -euo pipefail

mode="${1:-full}"

if [[ "$mode" == "quick" ]]; then
  mvn -q -DskipTests compile exec:java -Dexec.args="--quick --output=benchmark_results.csv --summary-output=benchmark_summary.csv"
else
  mvn -q -DskipTests compile exec:java -Dexec.args="--output=benchmark_results.csv --summary-output=benchmark_summary.csv"
fi

python3 scripts/plot_benchmark.py --input benchmark_summary.csv --output-dir plots
