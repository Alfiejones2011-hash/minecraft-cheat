#!/bin/sh
set -e
for v in 1.21.11 26.1.2 26.2 26.3 26.4; do gradle build -Pmc=$v; done
