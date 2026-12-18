#!/usr/bin/env python3
"""
Generates a small synthetic OSM street network around the centre of
Friedrichshafen. It is used by the automated GraphHopper tests (Prototyp 2)
so that the tests are reproducible without downloading real OSM data.

Usage: python3 scripts/erzeuge_testnetz.py > data/osm/testnetz-friedrichshafen.osm
"""

# Grid boundaries (decimal degrees) and spacing of roughly 100 m
LAT_MIN, LAT_MAX = 47.6505, 47.6640
LON_MIN, LON_MAX = 9.4700, 9.4900
LAT_STEP = 0.0009   # ~100 m
LON_STEP = 0.0013   # ~100 m at this latitude


def frange(start, stop, step):
    values = []
    v = start
    while v <= stop + 1e-9:
        values.append(round(v, 7))
        v += step
    return values


def main():
    lats = frange(LAT_MIN, LAT_MAX, LAT_STEP)
    lons = frange(LON_MIN, LON_MAX, LON_STEP)

    node_ids = {}
    out = ['<?xml version="1.0" encoding="UTF-8"?>',
           '<osm version="0.6" generator="menumatch-testnetz">',
           f'  <bounds minlat="{LAT_MIN}" minlon="{LON_MIN}" maxlat="{LAT_MAX}" maxlon="{LON_MAX}"/>']

    next_id = 1
    for i, lat in enumerate(lats):
        for j, lon in enumerate(lons):
            node_ids[(i, j)] = next_id
            out.append(f'  <node id="{next_id}" version="1" lat="{lat}" lon="{lon}"/>')
            next_id += 1

    way_id = 1000

    def way(nodes, tags):
        nonlocal way_id
        out.append(f'  <way id="{way_id}" version="1">')
        for n in nodes:
            out.append(f'    <nd ref="{n}"/>')
        for k, v in tags.items():
            out.append(f'    <tag k="{k}" v="{v}"/>')
        out.append('  </way>')
        way_id += 1

    # East-west streets (usable by car and on foot)
    for i in range(len(lats)):
        way([node_ids[(i, j)] for j in range(len(lons))],
            {"highway": "residential", "name": f"Querstrasse {i + 1}"})

    # North-south streets; every second street is a pedestrian zone (foot only)
    for j in range(len(lons)):
        tags = {"highway": "residential", "name": f"Laengsstrasse {j + 1}"}
        if j % 2 == 1:
            tags = {"highway": "pedestrian", "name": f"Fussgaengerzone {j + 1}"}
        way([node_ids[(i, j)] for i in range(len(lats))], tags)

    out.append('</osm>')
    print("\n".join(out))


if __name__ == "__main__":
    main()
