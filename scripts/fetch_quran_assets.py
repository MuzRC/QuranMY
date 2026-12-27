#!/usr/bin/env python3
"""
Skrip Penjana Aset Luar Talian QuranMY (MuzRC/QuranMY)
Mengambil data Al-Quran sahih daripada Al-Quran Cloud API:
  1. quran-uthmani     (Teks Arab Rasm Uthmani)
  2. ms.basmeih        (Terjemahan Abdullah Muhammad Basmeih - Bahasa Melayu)
  3. en.transliteration (Sebutan Rumi / Transliterasi)
Disimpan mampat ke: app/src/main/assets/quran_data.json.gz
Font Arab dimuat turun ke: app/src/main/assets/fonts/uthmanic_hafs.ttf
"""

import gzip
import json
import os
import sys
import urllib.request
import urllib.error

OUT_DATA = os.path.join("app", "src", "main", "assets", "quran_data.json.gz")
OUT_FONT = os.path.join("app", "src", "main", "assets", "fonts", "uthmanic_hafs.ttf")

EDITIONS = {
    "ar": "https://api.alquran.cloud/v1/quran/quran-uthmani",
    "ms": "https://api.alquran.cloud/v1/quran/ms.basmeih",
    "ru": "https://api.alquran.cloud/v1/quran/en.transliteration",
}

FONT_URLS = [
    ("KFGQPC Uthmanic Script HAFS", "https://cdn.jsdelivr.net/gh/mustafa0x/qpc-fonts@master/various-weights-and-versions/uthmanic_hafs_v20.ttf"),
    ("KFGQPC Uthmanic Script HAFS (Alt)", "https://raw.githubusercontent.com/mustafa0x/qpc-fonts/master/various-weights-and-versions/uthmanic_hafs_v20.ttf"),
    ("Amiri Quran (Google Fonts)", "https://raw.githubusercontent.com/google/fonts/main/ofl/amiriquran/AmiriQuran-Regular.ttf"),
]

HEADERS = {
    "User-Agent": "QuranMY-AssetFetcher/1.0 (https://github.com/MuzRC/QuranMY)"
}


def download_bytes(url, timeout=60):
    req = urllib.request.Request(url, headers=HEADERS)
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return resp.read()


def fetch_json_edition(label, url):
    print(f"[*] Memuat turun edisi {label} daripada {url} ...")
    raw = download_bytes(url, timeout=90)
    payload = json.loads(raw.decode("utf-8"))
    if payload.get("code") != 200 or "data" not in payload:
        raise RuntimeError(f"Respons API tidak sah untuk {label}: code={payload.get('code')}")
    surahs = payload["data"].get("surahs", [])
    if len(surahs) != 114:
        raise RuntimeError(f"Bilangan surah tidak tepat untuk {label}: {len(surahs)}")
    return surahs


def strip_bismillah_if_prepended(surah_num, ayah_num, text, basmalah_ref):
    cleaned = text.replace("\ufeff", "").strip()
    if surah_num in (1, 9) or ayah_num != 1:
        return cleaned
    if basmalah_ref and cleaned.startswith(basmalah_ref):
        stripped = cleaned[len(basmalah_ref):].strip()
        if stripped:
            return stripped
    return cleaned


def build_quran_bundle():
    ar_surahs = fetch_json_edition("quran-uthmani", EDITIONS["ar"])
    ms_surahs = fetch_json_edition("ms.basmeih", EDITIONS["ms"])
    ru_surahs = fetch_json_edition("en.transliteration", EDITIONS["ru"])

    # Rujukan tepat teks Bismillah daripada Surah Al-Fatihah Ayat 1 (edisi sama)
    basmalah_ref = ar_surahs[0]["ayahs"][0]["text"].replace("\ufeff", "").strip()

    bundle_surahs = []
    total_ayahs = 0

    for idx in range(114):
        s_ar = ar_surahs[idx]
        s_ms = ms_surahs[idx]
        s_ru = ru_surahs[idx]

        s_num = int(s_ar["number"])
        ayahs_ar = s_ar["ayahs"]
        ayahs_ms = s_ms["ayahs"]
        ayahs_ru = s_ru["ayahs"]

        if not (len(ayahs_ar) == len(ayahs_ms) == len(ayahs_ru)):
            raise RuntimeError(f"Bilangan ayat tidak sepadan pada Surah {s_num}")

        compact_ayahs = []
        for a_idx in range(len(ayahs_ar)):
            a_num = int(ayahs_ar[a_idx]["numberInSurah"])
            juz = int(ayahs_ar[a_idx].get("juz", 1))
            ar_txt = strip_bismillah_if_prepended(s_num, a_num, ayahs_ar[a_idx]["text"], basmalah_ref)
            ms_txt = ayahs_ms[a_idx]["text"].replace("\ufeff", "").strip()
            ru_txt = ayahs_ru[a_idx]["text"].replace("\ufeff", "").strip()

            compact_ayahs.append({
                "n": a_num,
                "j": juz,
                "a": ar_txt,
                "r": ru_txt,
                "m": ms_txt,
            })
            total_ayahs += 1

        bundle_surahs.append({
            "s": s_num,
            "v": compact_ayahs,
        })

    if total_ayahs != 6236:
        raise RuntimeError(f"Jumlah keseluruhan ayat tidak tepat: {total_ayahs} (dijangka 6236)")

    os.makedirs(os.path.dirname(OUT_DATA), exist_ok=True)
    bundle = {
        "source": "alquran.cloud (quran-uthmani, ms.basmeih, en.transliteration)",
        "totalSurahs": 114,
        "totalAyahs": total_ayahs,
        "surahs": bundle_surahs,
    }
    json_bytes = json.dumps(bundle, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    with gzip.open(OUT_DATA, "wb", compresslevel=9) as gz:
        gz.write(json_bytes)

    size_mb = os.path.getsize(OUT_DATA) / (1024 * 1024)
    print(f"[OK] Berjaya jana {OUT_DATA} (114 surah, {total_ayahs} ayat, {size_mb:.2f} MB).")


def download_arabic_font():
    os.makedirs(os.path.dirname(OUT_FONT), exist_ok=True)
    for name, url in FONT_URLS:
        try:
            print(f"[*] Memuat turun font {name} ...")
            data = download_bytes(url, timeout=60)
            if len(data) < 20000:
                print(f"    Amaran: Fail terlalu kecil ({len(data)} bytes), cuba sumber seterusnya.")
                continue
            header = data[:4]
            if header not in (b"\x00\x01\x00\x00", b"OTTO", b"true"):
                print(f"    Amaran: Header font tidak sah ({header!r}), cuba sumber seterusnya.")
                continue
            with open(OUT_FONT, "wb") as f:
                f.write(data)
            size_kb = os.path.getsize(OUT_FONT) / 1024
            print(f"[OK] Berjaya simpan font {name} ke {OUT_FONT} ({size_kb:.1f} KB).")
            return
        except Exception as e:
            print(f"    Gagal memuat turun {name}: {e}")
    print("[AMARAN] Semua pautan font gagal dicapai. Aplikasi akan guna font sistem sebagai sandaran.")


def main():
    force = "--force" in sys.argv
    if force or not os.path.exists(OUT_DATA):
        build_quran_bundle()
    else:
        print(f"[SKIP] {OUT_DATA} sudah wujud. Guna --force untuk muat turun semula.")

    if force or not os.path.exists(OUT_FONT):
        download_arabic_font()
    else:
        print(f"[SKIP] {OUT_FONT} sudah wujud. Guna --force untuk muat turun semula.")


if __name__ == "__main__":
    main()
