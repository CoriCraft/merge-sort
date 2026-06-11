#!/usr/bin/env python3
from __future__ import annotations

import argparse
import csv
from collections import defaultdict
from math import isfinite
from pathlib import Path


WIDTH = 980
HEIGHT = 820
PADDING_LEFT = 90
PADDING_RIGHT = 40
PANEL_LEFT = 38
PANEL_RIGHT = 942
PANEL_TOP_TITLE_Y = 62
PANEL_BOTTOM_TITLE_Y = 438
GLOBAL_TITLE_Y = 28
PANEL_BG = "#fbfcfe"
PANEL_BORDER = "#d8dee9"
GRID_COLOR = "#e9edf3"
TEXT_COLOR = "#1f2937"
SUBTEXT_COLOR = "#4b5563"

TOP_PANEL = {
    "plot_top": 92,
    "plot_bottom": 340,
}

BOTTOM_PANEL = {
    "plot_top": 468,
    "plot_bottom": 716,
}


def load_rows(path: Path):
    with path.open(newline="", encoding="utf-8") as handle:
        reader = csv.DictReader(handle)
        return list(reader)


def escape(text: str) -> str:
    return (
        text.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace('"', "&quot;")
    )


def svg_header(title: str) -> list[str]:
    return [
        '<?xml version="1.0" encoding="UTF-8"?>',
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{HEIGHT}" viewBox="0 0 {WIDTH} {HEIGHT}">',
        '<rect width="100%" height="100%" fill="#ffffff"/>',
        f'<text x="{WIDTH / 2}" y="{GLOBAL_TITLE_Y}" text-anchor="middle" font-family="Arial, sans-serif" font-size="20" font-weight="700" fill="{TEXT_COLOR}">{escape(title)}</text>',
    ]


def svg_footer() -> list[str]:
    return ["</svg>"]


def write_svg(path: Path, title: str, body_lines: list[str]) -> None:
    svg = svg_header(title) + body_lines + svg_footer()
    path.write_text("\n".join(svg), encoding="utf-8")


def palette(index: int) -> str:
    colors = ["#2563eb", "#f97316", "#16a34a", "#dc2626", "#7c3aed", "#0f766e"]
    return colors[index % len(colors)]


def format_tick(value: float) -> str:
    if abs(value) >= 100:
        return f"{value:.0f}"
    if abs(value) >= 10:
        return f"{value:.1f}".rstrip("0").rstrip(".")
    return f"{value:.3f}".rstrip("0").rstrip(".")


def scale_x(index: int, count: int, left: float, right: float) -> float:
    if count <= 1:
        return (left + right) / 2
    return left + (right - left) * index / (count - 1)


def scale_y(value: float, min_value: float, max_value: float, top: float, bottom: float) -> float:
    if max_value <= min_value:
        return (top + bottom) / 2
    return bottom - (value - min_value) * (bottom - top) / (max_value - min_value)


def draw_axes(
    lines: list[str],
    x_values: list[float],
    min_y: float,
    max_y: float,
    x_label: str,
    y_label: str,
    plot_top: float,
    plot_bottom: float,
) -> None:
    x0 = PADDING_LEFT
    x1 = WIDTH - PADDING_RIGHT
    y0 = plot_bottom
    y1 = plot_top

    lines.append(
        f'<rect x="{PANEL_LEFT}" y="{plot_top - 26}" width="{PANEL_RIGHT - PANEL_LEFT}" height="{plot_bottom - plot_top + 48}" rx="18" ry="18" fill="{PANEL_BG}" stroke="{PANEL_BORDER}" stroke-width="1.2"/>'
    )
    lines.append(f'<line x1="{x0}" y1="{y0}" x2="{x1}" y2="{y0}" stroke="#222" stroke-width="2"/>')
    lines.append(f'<line x1="{x0}" y1="{y0}" x2="{x0}" y2="{y1}" stroke="#222" stroke-width="2"/>')

    lines.append(
        f'<text x="{(x0 + x1) / 2}" y="{plot_bottom + 46}" text-anchor="middle" font-family="Arial, sans-serif" font-size="14" fill="{TEXT_COLOR}">{escape(x_label)}</text>'
    )
    lines.append(
        f'<text x="28" y="{(y0 + y1) / 2}" text-anchor="middle" font-family="Arial, sans-serif" font-size="14" fill="{TEXT_COLOR}" transform="rotate(-90 28 {(y0 + y1) / 2})">{escape(y_label)}</text>'
    )

    if len(x_values) <= 5:
        tick_indexes = list(range(len(x_values)))
    else:
        raw_indexes = [0, len(x_values) // 4, len(x_values) // 2, (3 * len(x_values)) // 4, len(x_values) - 1]
        tick_indexes = sorted(set(raw_indexes))

    for index in tick_indexes:
        value = x_values[index]
        x = scale_x(index, len(x_values), x0, x1)
        lines.append(f'<line x1="{x:.1f}" y1="{y0}" x2="{x:.1f}" y2="{y0 + 6}" stroke="#222" stroke-width="1"/>')
        lines.append(
            f'<text x="{x:.1f}" y="{y0 + 22}" text-anchor="middle" font-family="Arial, sans-serif" font-size="11" fill="{SUBTEXT_COLOR}">{escape(format_tick(value))}</text>'
        )

    for index in range(6):
        ratio = index / 5 if 5 else 0
        y_value = max_y - (max_y - min_y) * ratio
        y = scale_y(y_value, min_y, max_y, y1, y0)
        lines.append(f'<line x1="{x0 - 6}" y1="{y:.1f}" x2="{x0}" y2="{y:.1f}" stroke="#222" stroke-width="1"/>')
        lines.append(
            f'<text x="{x0 - 10}" y="{y + 4:.1f}" text-anchor="end" font-family="Arial, sans-serif" font-size="11" fill="{SUBTEXT_COLOR}">{escape(format_tick(y_value))}</text>'
        )
        if index < 5:
            lines.append(
                f'<line x1="{x0}" y1="{y:.1f}" x2="{x1}" y2="{y:.1f}" stroke="{GRID_COLOR}" stroke-width="1" stroke-dasharray="3 3"/>'
            )


def draw_panel(
    lines: list[str],
    panel_title: str,
    panel_title_y: float,
    x_values: list[float],
    series: list[tuple[str, list[float]]],
    x_label: str,
    y_label: str,
    plot_top: float,
    plot_bottom: float,
) -> None:
    values = [value for _, ys in series for value in ys if isfinite(value)]
    if not values:
        values = [0.0]
    min_y = min(values)
    max_y = max(values)
    if min_y == max_y:
        spread = abs(min_y) * 0.05 if min_y else 1.0
        min_y -= spread
        max_y += spread

    draw_axes(lines, x_values, min_y, max_y, x_label, y_label, plot_top, plot_bottom)

    x0 = PADDING_LEFT
    x1 = WIDTH - PADDING_RIGHT
    legend_x = x1 - 255
    legend_y = plot_top + 12

    lines.append(
        f'<text x="{x0}" y="{panel_title_y}" font-family="Arial, sans-serif" font-size="15" font-weight="700" fill="{TEXT_COLOR}">{escape(panel_title)}</text>'
    )

    for idx, (name, ys) in enumerate(series):
        color = palette(idx)
        coords = []
        for point_index, value in enumerate(ys):
            x = scale_x(point_index, len(x_values), x0, x1)
            y = scale_y(value, min_y, max_y, plot_top, plot_bottom)
            coords.append(f"{x:.1f},{y:.1f}")
            lines.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="4" fill="{color}"/>')
        lines.append(
            f'<polyline points="{" ".join(coords)}" fill="none" stroke="{color}" stroke-width="3" stroke-linejoin="round" stroke-linecap="round"/>'
        )

    for idx, (name, _) in enumerate(series):
        y = legend_y + idx * 22
        color = palette(idx)
        lines.append(f'<rect x="{legend_x}" y="{y - 12}" width="14" height="14" fill="{color}"/>')
        lines.append(
            f'<text x="{legend_x + 20}" y="{y}" font-family="Arial, sans-serif" font-size="13" fill="{TEXT_COLOR}">{escape(name)}</text>'
        )

def plot_complete_thread_chart(rows, output_dir: Path) -> None:
    grouped = defaultdict(list)
    for row in rows:
        key = (row["Distribution"], int(row["DataSize"]), int(row["Threshold"]))
        grouped[key].append(row)

    for (distribution, data_size, threshold), items in grouped.items():
        items.sort(key=lambda item: int(item["ThreadCount"]))
        x_values = [int(item["ThreadCount"]) for item in items]
        sequential = [float(item["Sequential(ms)"]) for item in items]
        arrays_sort = [float(item["ArraysSort(ms)"]) for item in items]
        arrays_parallel = [float(item["ArraysParallelSort(ms)"]) for item in items]
        parallel = [float(item["Parallel(ms)"]) for item in items]
        speedup_seq = [float(item["SpeedupVsSequential"]) for item in items]
        speedup_arrays = [float(item["SpeedupVsArraysSort"]) for item in items]

        title = f"Thread Scaling - {distribution}, size={data_size}, threshold={threshold}"
        path = output_dir / f"speedup_threads_{distribution}_{data_size}_{threshold}.svg"
        lines: list[str] = []
        draw_panel(
            lines,
            f"Execution Time (ms) - {distribution}, size={data_size}, threshold={threshold}",
            PANEL_TOP_TITLE_Y,
            x_values,
            [
                ("SequentialMergeSort", sequential),
                ("Arrays.sort", arrays_sort),
                ("Arrays.parallelSort", arrays_parallel),
                ("ParallelMergeSort(ForkJoin)", parallel),
            ],
            "Thread Count",
            "Execution Time (ms)",
            TOP_PANEL["plot_top"],
            TOP_PANEL["plot_bottom"],
        )
        draw_panel(
            lines,
            f"Speedup - {distribution}, size={data_size}, threshold={threshold}",
            PANEL_BOTTOM_TITLE_Y,
            x_values,
            [
                ("Speedup vs Sequential", speedup_seq),
                ("Speedup vs Arrays.sort", speedup_arrays),
            ],
            "Thread Count",
            "Speedup",
            BOTTOM_PANEL["plot_top"],
            BOTTOM_PANEL["plot_bottom"],
        )
        write_svg(path, title, lines)


def plot_complete_threshold_chart(rows, output_dir: Path) -> None:
    grouped = defaultdict(list)
    for row in rows:
        key = (row["Distribution"], int(row["DataSize"]), int(row["ThreadCount"]))
        grouped[key].append(row)

    for (distribution, data_size, thread_count), items in grouped.items():
        items.sort(key=lambda item: int(item["Threshold"]))
        x_values = [int(item["Threshold"]) for item in items]
        sequential = [float(item["Sequential(ms)"]) for item in items]
        arrays_sort = [float(item["ArraysSort(ms)"]) for item in items]
        arrays_parallel = [float(item["ArraysParallelSort(ms)"]) for item in items]
        parallel = [float(item["Parallel(ms)"]) for item in items]
        speedup_seq = [float(item["SpeedupVsSequential"]) for item in items]
        speedup_arrays = [float(item["SpeedupVsArraysSort"]) for item in items]

        title = f"Threshold Tuning - {distribution}, size={data_size}, threads={thread_count}"
        path = output_dir / f"threshold_tuning_{distribution}_{data_size}_{thread_count}.svg"
        lines: list[str] = []
        draw_panel(
            lines,
            f"Execution Time (ms) - {distribution}, size={data_size}, threads={thread_count}",
            PANEL_TOP_TITLE_Y,
            x_values,
            [
                ("SequentialMergeSort", sequential),
                ("Arrays.sort", arrays_sort),
                ("Arrays.parallelSort", arrays_parallel),
                ("ParallelMergeSort(ForkJoin)", parallel),
            ],
            "Threshold",
            "Execution Time (ms)",
            TOP_PANEL["plot_top"],
            TOP_PANEL["plot_bottom"],
        )
        draw_panel(
            lines,
            f"Speedup - {distribution}, size={data_size}, threads={thread_count}",
            PANEL_BOTTOM_TITLE_Y,
            x_values,
            [
                ("Speedup vs Sequential", speedup_seq),
                ("Speedup vs Arrays.sort", speedup_arrays),
            ],
            "Threshold",
            "Speedup",
            BOTTOM_PANEL["plot_top"],
            BOTTOM_PANEL["plot_bottom"],
        )
        write_svg(path, title, lines)


def main() -> None:
    parser = argparse.ArgumentParser(description="Plot benchmark summary CSV files to SVG.")
    parser.add_argument("--input", default="benchmark_summary.csv", help="Path to benchmark_summary.csv")
    parser.add_argument("--output-dir", default="plots", help="Directory for generated SVGs")
    args = parser.parse_args()

    input_path = Path(args.input)
    output_dir = Path(args.output_dir)
    output_dir.mkdir(parents=True, exist_ok=True)

    rows = load_rows(input_path)
    if not rows:
        raise SystemExit(f"No rows found in {input_path}")

    plot_complete_thread_chart(rows, output_dir)
    plot_complete_threshold_chart(rows, output_dir)
    print(f"Wrote SVG plots to {output_dir.resolve()}")


if __name__ == "__main__":
    main()
