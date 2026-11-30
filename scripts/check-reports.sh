#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
java com.sun.tools.javac.Main -d "$OUT" \
  src/main/java/com/laundry/util/DatabaseUtil.java \
  src/main/java/com/laundry/model/SavedReport.java \
  src/main/java/com/laundry/dao/SavedReportDAO.java \
  src/main/java/com/laundry/service/SavedReportService.java \
  src/test/java/com/laundry/service/SavedReportValidationCheck.java
java -cp "$OUT" com.laundry.service.SavedReportValidationCheck
