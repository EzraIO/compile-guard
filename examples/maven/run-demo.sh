#!/bin/sh
set -eu

demo_dir=$(CDPATH= cd -- "$(dirname "$0")" && pwd)
project_dir=$(CDPATH= cd -- "$demo_dir/../.." && pwd)
requested_case="--all"
if [ "$#" -gt 0 ]; then
    requested_case=$1
fi

if [ "$requested_case" != "--all" ] && ! grep -F "${requested_case}|" "$demo_dir/cases.txt" >/dev/null; then
    echo "Unknown CompileGuard demo case: $requested_case" >&2
    exit 2
fi

echo "Installing the local CompileGuard snapshot."
mvn --batch-mode --no-transfer-progress --file "$project_dir/pom.xml" -DskipTests install >/dev/null

matched=0
while IFS='|' read -r case_name processor_mode expected_result expected_code description; do
    case "$case_name" in
        ""|\#*) continue ;;
    esac
    if [ "$requested_case" != "--all" ] && [ "$requested_case" != "$case_name" ]; then
        continue
    fi
    matched=1
    log_file=$(mktemp "${TMPDIR:-/tmp}/compile-guard-demo.XXXXXX")
    if mvn --batch-mode --no-transfer-progress --file "$demo_dir/pom.xml" \
            -Dcompile.guard.case="$case_name" \
            -Dcompile.guard.mode="$processor_mode" \
            clean compile >"$log_file" 2>&1; then
        actual_result="success"
    else
        actual_result="failure"
    fi
    if [ "$actual_result" != "$expected_result" ]; then
        echo "Case '$case_name' expected $expected_result but completed with $actual_result." >&2
        cat "$log_file" >&2
        rm -f "$log_file"
        exit 1
    fi
    if [ -n "$expected_code" ] && ! grep -F "[$expected_code]" "$log_file" >/dev/null; then
        echo "Case '$case_name' did not emit expected diagnostic [$expected_code]." >&2
        cat "$log_file" >&2
        rm -f "$log_file"
        exit 1
    fi
    rm -f "$log_file"
    echo "PASS $case_name - $description"
done < "$demo_dir/cases.txt"

if [ "$matched" -ne 1 ]; then
    echo "No CompileGuard demo case matched: $requested_case" >&2
    exit 2
fi

echo "CompileGuard Maven demo completed successfully."
