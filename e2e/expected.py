#!/usr/bin/env python3
"""Expected result of a query, computed straight from the input CSVs (no Java code involved).

Usage:
    expected.py DATA_DIR CITY QUERY [-Dmin=N] [-Dn=N] [-Dname=SPECIES] [--out FILE] [--check QUERY_CSV]

DATA_DIR holds arbolesBUE.csv, arbolesVAN.csv, barriosBUE.csv and barriosVAN.csv. The -D options are the same
ones the client takes. --out writes the expected CSV; --check compares it, row by row after CSV parsing, with
the client's output (which must be valid UTF-8) and exits with status 1 if they differ.

Rules, as documented in the README:
- queries 1 and 3 truncate (never round) to 2 decimals, order by that truncated value (descending) and break
  ties alphabetically; query 3 cuts at n after sorting;
- query 2 counts every tree of each street and, on a tie, keeps the alphabetically first street;
- arbolesBUE.csv (and barriosBUE.csv) are Windows-1252, the Vancouver files UTF-8 (they are plain ASCII).

Averages and ratios are computed with exact fractions, so the expected values don't depend on floating point.
"""
import csv
import difflib
import os
import sys
from collections import Counter, defaultdict
from decimal import Decimal
from fractions import Fraction

ENCODINGS = {'BUE': 'cp1252', 'VAN': 'utf-8'}
# neighbourhood, street, species, diameter
TREE_COLUMNS = {
    'BUE': ('comuna', 'calle_nombre', 'nombre_cientifico', 'diametro_altura_pecho'),
    'VAN': ('NEIGHBOURHOOD_NAME', 'STD_STREET', 'COMMON_NAME', 'DIAMETER'),
}
HEADERS = {
    1: ['BARRIO', 'ARBOLES_POR_HABITANTE'],
    2: ['BARRIO', 'CALLE_CON_MAS_ARBOLES', 'ARBOLES'],
    3: ['NOMBRE_CIENTIFICO', 'PROMEDIO_DIAMETRO'],
    4: ['Barrio A', 'Barrio B'],
    5: ['Grupo', 'Barrio A', 'Barrio B'],
}


def read_csv(path, encoding):
    with open(path, encoding=encoding, newline='') as f:
        yield from csv.DictReader(f, delimiter=';')


def load_trees(data, city):
    nb, street, species, diameter = TREE_COLUMNS[city]
    path = os.path.join(data, 'arboles%s.csv' % city)
    return [(row[nb], row[street], row[species], Decimal(row[diameter]))
            for row in read_csv(path, ENCODINGS[city])]


def load_populations(data, city):
    path = os.path.join(data, 'barrios%s.csv' % city)
    return {row['nombre']: int(row['habitantes']) for row in read_csv(path, ENCODINGS[city])}


def truncate2(value):
    """Non-negative Fraction -> (hundredths, 'x.yy'), truncated."""
    hundredths = value * 100
    whole = hundredths.numerator // hundredths.denominator
    # Java drops floating-point noise below 1e-10 before truncating; make sure no exact value sits that close
    # under a 2-decimal boundary, where the two could legitimately disagree.
    if hundredths != whole and whole + 1 - hundredths < Fraction(1, 10 ** 6):
        raise SystemExit('value %s is too close to %d/100 to call' % (float(value), whole + 1))
    return whole, '%d.%02d' % divmod(whole, 100)


def by_truncated_value(values):
    """{name: Fraction} -> [[name, 'x.yy']] by truncated value descending, then name."""
    rows = [(truncate2(v), name) for name, v in values.items()]
    rows.sort(key=lambda r: (-r[0][0], r[1]))
    return [[name, text] for (_, text), name in rows]


def pairs(names):
    names = sorted(names)
    return [[a, b] for i, a in enumerate(names) for b in names[i + 1:]]


def query1(trees, populations, opts):
    counts = Counter(t[0] for t in trees)
    return by_truncated_value({nb: Fraction(c, populations[nb]) for nb, c in counts.items()})


def query2(trees, populations, opts):
    minimum = int(opts['min'])
    streets = defaultdict(Counter)
    for nb, street, _, _ in trees:
        streets[nb][street] += 1
    rows = []
    for nb in sorted(streets):
        top = max(streets[nb].values())
        street = min(s for s, c in streets[nb].items() if c == top)
        if top >= minimum:
            rows.append([nb, street, str(top)])
    return rows


def query3(trees, populations, opts):
    n = int(opts['n'])
    sums, counts = defaultdict(Decimal), Counter()
    for _, _, species, diameter in trees:
        sums[species] += diameter
        counts[species] += 1
    return by_truncated_value({s: Fraction(sums[s]) / counts[s] for s in sums})[:n]


def query4(trees, populations, opts):
    minimum, name = int(opts['min']), opts['name']
    counts = Counter(t[0] for t in trees if t[2] == name)
    return pairs(nb for nb, c in counts.items() if c >= minimum)


def query5(trees, populations, opts):
    groups = defaultdict(list)
    for nb, c in Counter(t[0] for t in trees).items():
        groups[c - c % 1000].append(nb)
    return [[str(g)] + p for g in sorted(groups, reverse=True) for p in pairs(groups[g])]


QUERIES = {1: query1, 2: query2, 3: query3, 4: query4, 5: query5}


def main(argv):
    if len(argv) < 3:
        raise SystemExit(__doc__)
    data, city, query = argv[0], argv[1], int(argv[2])
    opts, out, check = {}, None, None
    rest = iter(argv[3:])
    for arg in rest:
        if arg.startswith('-D'):
            key, _, value = arg[2:].partition('=')
            opts[key] = value
        elif arg == '--out':
            out = next(rest)
        elif arg == '--check':
            check = next(rest)
        else:
            raise SystemExit('unknown argument %r' % arg)

    trees = load_trees(data, city)
    populations = load_populations(data, city) if query == 1 else None
    expected = [HEADERS[query]] + QUERIES[query](trees, populations, opts)

    if out:
        with open(out, 'w', encoding='utf-8', newline='') as f:
            csv.writer(f, delimiter=';', lineterminator='\n').writerows(expected)
    if check is None:
        if not out:
            csv.writer(sys.stdout, delimiter=';', lineterminator='\n').writerows(expected)
        return 0

    with open(check, encoding='utf-8', newline='') as f:
        actual = list(csv.reader(f, delimiter=';'))
    label = 'query%d %s %s' % (query, city, ' '.join('-D%s=%s' % kv for kv in sorted(opts.items())))
    if actual == expected:
        print('OK   %s: %d rows match' % (label, len(expected) - 1))
        return 0
    print('FAIL %s: output differs from the expected result' % label)
    diff = difflib.unified_diff([';'.join(r) for r in expected], [';'.join(r) for r in actual],
                                'expected', check, lineterm='')
    print('\n'.join(diff))
    return 1


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
