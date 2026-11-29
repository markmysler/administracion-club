"""Grafo de dependencias entre módulos de la capa de dominio y sus ciclos (regla 5 del 04B, versión 7.0).

Una clase de <modulo>/dominio depende del módulo B si su fuente referencia ar.edu.ub.club.B. (imports o nombres
calificados, cualquier capa); compartido no cuenta. Uso, desde la raíz del repositorio:

    python herramientas/grafo_dominio.py implementacion-6.0 HEAD
"""
import re, subprocess, sys
REPO = '.'
PRE = 'src/main/java/ar/edu/ub/club/'
REF = re.compile(r'ar\.edu\.ub\.club\.([a-z]+)\.')

def archivos(rev):
    out = subprocess.run(['git', '-C', REPO, 'ls-tree', '-r', '--name-only', rev, PRE],
                         capture_output=True, text=True, check=True).stdout.split()
    return [f for f in out if re.match(PRE + r'[a-z]+/dominio/.*\.java$', f)]

def grafo(rev):
    g = {}
    for f in archivos(rev):
        mod = f[len(PRE):].split('/')[0]
        txt = subprocess.run(['git', '-C', REPO, 'show', f'{rev}:{f}'], capture_output=True,
                             text=True, encoding='utf-8', check=True).stdout
        dest = {m for m in REF.findall(txt) if m not in (mod, 'compartido')}
        g.setdefault(mod, set()).update(dest)
    return g

def ciclos(g):
    res = []
    def dfs(n, camino):
        for v in sorted(g.get(n, ())):
            if v == camino[0]:
                res.append(camino + [v])
            elif v not in camino and v > camino[0]:
                dfs(v, camino + [v])
    for n in sorted(g):
        dfs(n, [n])
    return res

for rev in sys.argv[1:]:
    g = grafo(rev)
    print(f'== {rev}')
    for k in sorted(g):
        print(f'  {k} -> {", ".join(sorted(g[k])) or "-"}')
    c = ciclos(g)
    print(f'  ciclos: {len(c)}')
    for x in c:
        print('   ', ' -> '.join(x))
