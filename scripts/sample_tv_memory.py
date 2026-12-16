"""Sample the running TV app over ADB without launching it or changing playback."""
import argparse
import csv
import re
import statistics
import subprocess
import sys
import time


def pss_kib(report):
    # Android versions differ in whether the summary or table has the total.
    for pattern in (r"^\s*TOTAL PSS:\s*(\d+)", r"^\s*TOTAL\s+(\d+)"):
        match = re.search(pattern, report, re.MULTILINE)
        if match:
            return int(match.group(1))
    raise ValueError("No PSS total found. Check that the selected app is running.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", help="ADB device serial if more than one is connected")
    parser.add_argument("--package", default="tv.sportslite.player.debug")
    parser.add_argument("--samples", type=int, default=12)
    parser.add_argument("--interval", type=int, default=5, help="Seconds between samples")
    args = parser.parse_args()
    if not re.fullmatch(r"[A-Za-z]\w*(?:\.[A-Za-z]\w*)+", args.package):
        parser.error("Invalid Android package name")
    if min(args.samples, args.interval) < 1:
        parser.error("Samples and interval must be positive")
    adb = ["adb"] + (["-s", args.serial] if args.serial else [])
    writer = csv.writer(sys.stdout)
    writer.writerow(["package", "elapsed_seconds", "pss_kib"])
    start = time.monotonic()
    readings = []
    for i in range(args.samples):
        time.sleep(max(0, start + i * args.interval - time.monotonic()))
        report = subprocess.check_output(
            adb + ["shell", "dumpsys", "meminfo", args.package], text=True, timeout=30
        )
        readings.append(pss_kib(report))
        writer.writerow([args.package, round(time.monotonic() - start, 2), readings[-1]])
        sys.stdout.flush()
    print(f"Median {statistics.median(readings)/1024:.1f} MiB, "
          f"sampled peak {max(readings)/1024:.1f} MiB", file=sys.stderr)


if __name__ == "__main__":
    try:
        main()
    except (OSError, subprocess.SubprocessError, ValueError) as error:
        sys.exit(str(error))
