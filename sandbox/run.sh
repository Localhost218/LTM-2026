#!/usr/bin/env bash
# LTM-2026 sandbox launcher (Git Bash / WSL / Linux).
#
#   ./run.sh                          # menu, mac dinh de thi random 60 phut
#   ./run.sh --mode=exam --minutes=60
#   ./run.sh --mode=proto --proto=TCP
#   ./run.sh --mode=one --q=TB01SUMD
#   ./run.sh --list
#   ./run.sh --selftest               # kiem tra ca 48 de sinh duoc, khong mo cong
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo="$(dirname "$here")"
out="$here/out"
src="$here/src"

# ---- tim JDK ----
find_jdk() {
    if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/javac" ]]; then
        echo "$JAVA_HOME/bin"
        return
    fi
    if command -v javac >/dev/null 2>&1; then
        dirname "$(command -v javac)"
        return
    fi
    local base
    for base in "$HOME/.jdks" /usr/lib/jvm "/c/Program Files/Java" "/c/Program Files/Eclipse Adoptium"; do
        [[ -d "$base" ]] || continue
        local cand
        cand="$(find "$base" -maxdepth 2 -name javac -type f 2>/dev/null | sort -r | head -1 || true)"
        if [[ -n "$cand" ]]; then
            dirname "$cand"
            return
        fi
    done
}

bin="$(find_jdk || true)"
if [[ -z "$bin" ]]; then
    echo "Khong tim thay JDK (can javac). Dat JAVA_HOME roi chay lai." >&2
    exit 1
fi
echo "JDK: $bin"

# ---- cac model / interface dung chung voi bai lam cua sinh vien ----
# Phai la CHINH nhung file trong repo, de serialVersionUID va field khop tuyet doi.
shared=(
    "code/TCP/Laptop.java" "code/TCP/Customer.java"
    "code/UDP/Student.java" "code/UDP/Employee.java" "code/UDP/Product.java" "code/UDP/PricedProduct.java"
    "code/RMI/Student.java" "code/RMI/Book.java" "code/RMI/Employee.java"
    "code/RMI/DataService.java" "code/RMI/CharacterService.java" "code/RMI/ByteService.java"
    "code/RMI/ObjectService.java"
)

sources=()
for f in "${shared[@]}"; do
    if [[ ! -f "$repo/$f" ]]; then
        echo "Thieu file dung chung: $repo/$f" >&2
        exit 1
    fi
    sources+=("$repo/$f")
done
while IFS= read -r f; do sources+=("$f"); done < <(find "$src" -name '*.java' | sort)

# ---- build neu can ----
stamp="$out/.built"
need=1
if [[ -f "$stamp" && -f "$out/judge/Sandbox.class" ]]; then
    need=0
    for f in "${sources[@]}"; do
        if [[ "$f" -nt "$stamp" ]]; then
            need=1
            break
        fi
    done
fi

if [[ $need -eq 1 ]]; then
    echo "Bien dich..."
    mkdir -p "$out"
    "$bin/javac" -d "$out" -encoding UTF-8 -nowarn "${sources[@]}"
    date -Iseconds > "$stamp"
fi

# ---- chay ----
exec "$bin/java" \
    -Dfile.encoding=UTF-8 \
    -Dsun.stdout.encoding=UTF-8 \
    -Djava.rmi.server.hostname=127.0.0.1 \
    -cp "$out" judge.Sandbox "$@"
