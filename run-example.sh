#!/usr/bin/env sh
set -eu

mvn -q test-compile
java -cp target/classes dev.learningmarket.MarketplaceWorkerApplication
