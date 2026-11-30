#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
java com.sun.tools.javac.Main -d "$OUT" \
 src/main/java/com/laundry/model/Role.java \
 src/main/java/com/laundry/model/User.java \
 src/main/java/com/laundry/util/DatabaseUtil.java \
 src/main/java/com/laundry/dao/UserDAO.java \
 src/main/java/com/laundry/service/UserManagementPolicy.java \
 src/test/java/com/laundry/service/UserManagementPolicyCheck.java
java -cp "$OUT" com.laundry.service.UserManagementPolicyCheck
