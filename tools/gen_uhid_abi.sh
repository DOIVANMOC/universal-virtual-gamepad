#!/bin/sh
# Cần gcc và linux-libc-dev (Linux/WSL). Tạo tools/uhid_abi.txt từ header thật.
set -e
cd "$(dirname "$0")"
gcc -o /tmp/uhid_abi uhid_abi.c
/tmp/uhid_abi > uhid_abi.txt
echo "Đã tạo tools/uhid_abi.txt ($(wc -l < uhid_abi.txt) dòng)"
