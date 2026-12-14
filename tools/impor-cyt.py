#!/usr/bin/env python3
"""Salin daftar debloat CleanYourTV (MIT) ke tools/debloat/cyt/.
Pakai: python tools/impor-cyt.py <folder-klon-cleanyourtv>"""
import json, pathlib, subprocess, sys
src = pathlib.Path(sys.argv[1]); out = pathlib.Path(__file__).parent / "debloat" / "cyt"
out.mkdir(parents=True, exist_ok=True)
rev = subprocess.check_output(["git", "-C", str(src), "rev-parse", "--short", "HEAD"], text=True).strip()
rows = []
for d in sorted((src / "examples").iterdir()):
    if not (d / "debloat.txt").is_file() or not (d / "tv.json").is_file():
        continue
    info = json.loads((d / "tv.json").read_text(encoding="utf-8"))
    if "Fire" in info.get("brand", ""):  # Fire TV tidak didukung Serambi TV
        continue
    head = f"# Dari CleanYourTV (MIT, Copyright (c) 2026 Gathin), examples/{d.name}, commit {rev}.\n"
    (out / f"{d.name}.txt").write_text(head + (d / "debloat.txt").read_text(encoding="utf-8"), encoding="utf-8", newline="\n")
    rows.append((info.get("brand", ""), info.get("tv", d.name), info.get("os", ""), d.name))
(out / "LICENSE").write_text((src / "LICENSE").read_text(encoding="utf-8"), encoding="utf-8", newline="\n")
clean = lambda s: str(s).replace("|", "/")
table = "".join(f"| {clean(b)} | {clean(t)} | {clean(o)} | {f}.txt |\n" for b, t, o, f in sorted(rows))
(out / "INDEKS.md").write_text(f"# {len(rows)} daftar dari CleanYourTV (commit {rev})\n\nBelum diuji oleh Serambi TV. Selalu lihat rencananya dulu.\n\n| Merek | TV | Sistem | Berkas |\n|---|---|---|---|\n{table}", encoding="utf-8", newline="\n")
print(len(rows), "daftar disalin, commit", rev)
