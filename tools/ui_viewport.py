"""Native XML scroll visibility and touch geometry; independent of device drivers."""
from __future__ import annotations
import re
import xml.etree.ElementTree as ET


def center_in_scroll_viewport(tree: ET.Element, node: ET.Element, width: int, height: int,
                              *, require_scroll_clearance: bool = False) -> bool:
    """Check the tap center; optionally reject bounds touching a scroll clip edge.

    UIAutomator can report only the clipped sliver of a Compose control. For an
    action that must be fully revealed, require its reported rectangle to clear
    every visible scroll ancestor by more than one pixel before using its center.
    """
    values = re.findall(r"-?\d+", node.get("bounds", ""))
    if len(values) != 4:
        return False
    x1, y1, x2, y2 = map(int, values)
    cx, cy = (x1 + x2) / 2, (y1 + y2) / 2
    if not (0 < cx < width and 0 < cy < height):
        return False
    parents = {child: parent for parent in tree.iter("node") for child in parent}
    parent = parents.get(node)
    while parent is not None:
        if parent.get("scrollable") == "true":
            bounds = re.findall(r"-?\d+", parent.get("bounds", ""))
            if len(bounds) == 4:
                left, top, right, bottom = map(int, bounds)
                if not (left + 2 < cx < right - 2 and top + 2 < cy < bottom - 2):
                    return False
                if require_scroll_clearance and not (
                        max(0, left) + 1 < x1 and max(0, top) + 1 < y1 and
                        x2 < min(width, right) - 1 and y2 < min(height, bottom) - 1):
                    return False
        parent = parents.get(parent)
    return True


def scroll_gesture(tree: ET.Element, width: int, height: int, toward_top: bool = False) -> dict:
    """Use the foreground vertical list's visible bounds, including modal lists."""
    candidates = []
    for node in tree.iter("node"):
        if node.get("scrollable") != "true" or node.get("enabled", "true") != "true":
            continue
        values = re.findall(r"-?\d+", node.get("bounds", ""))
        if len(values) != 4:
            continue
        left, top, right, bottom = map(int, values)
        left, top, right, bottom = max(0, left), max(0, top), min(width, right), min(height, bottom)
        if right - left > width * .45 and bottom - top > height * .12:
            candidates.append((node, left, top, right, bottom))
    if not candidates:
        raise RuntimeError("No visible vertical scroll container for the requested UI action")
    # A foreground dialog is emitted after its underlying workshop list.
    node, left, top, right, bottom = candidates[-1]
    first, last = ((.20, .80) if toward_top else (.80, .20))
    return {"resource_id": node.get("resource-id", ""), "bounds": [left, top, right, bottom],
            "from": [(left + right) // 2, round(top + (bottom - top) * first)],
            "to": [(left + right) // 2, round(top + (bottom - top) * last)]}

