"""Curvas de tempo: o jeito como um valor sai de uma pose e chega na outra.

Tudo trabalha com vetores de tempo do numpy (o clipe inteiro de uma vez). Duas famílias:
- K(t, chaves): pose a pose. Cada chave é (tempo, valor) ou (tempo, valor, jeito); o jeito diz como se CHEGA nela.
- F(t, chaves): curva que passa pelas chaves sem parar nelas (para arcos e balanços).

Jeitos de chegar:
  io     sai e chega devagar (padrão)            sai    arranca com força e assenta (golpe, susto)
  entra  sai devagar e chega voando (queda, bote) lin    velocidade igual
  tiro   quase tudo no primeiro terço (estalo)    volta  passa um pouco do ponto e volta (peso, elástico)
  mola   passa, volta e balança até parar         fica   segura o valor anterior e troca no fim (degrau)
"""
import numpy as np

def _io(u): return u * u * u * (u * (6 * u - 15) + 10)
def _sai(u): return 1 - (1 - u) ** 3
def _entra(u): return u ** 3
def _tiro(u): return 1 - (1 - u) ** 6
def _volta(u, s=1.9): v = u - 1; return v * v * ((s + 1) * v + s) + 1
def _mola(u): return 1 - np.exp(-5.2 * u) * np.cos(13.5 * u) * (1 - u) ** .6
def _recua(u, s=1.7): return u * u * ((s + 1) * u - s)

JEITOS = {"io": _io, "sai": _sai, "entra": _entra, "lin": lambda u: u, "tiro": _tiro, "volta": _volta, "mola": _mola,
          "recua": _recua, "fica": lambda u: (u >= 1).astype(float), "suave": lambda u: u * u * (3 - 2 * u)}

def K(t, chaves):
    """Pose a pose: chaves = [(tempo, valor[, jeito]), ...]. Antes da primeira e depois da última, segura."""
    t = np.asarray(t, float); r = np.full(t.shape, float(chaves[0][1]))
    for a, b in zip(chaves, chaves[1:]):
        t0, v0, t1, v1 = a[0], a[1], b[0], b[1]; j = b[2] if len(b) > 2 else "io"
        m = t >= t0
        u = np.clip((t[m] - t0) / max(1e-9, t1 - t0), 0, 1)
        r[m] = v0 + (v1 - v0) * JEITOS[j](u)
    return r

def F(t, chaves, laco=None):
    """Curva que passa pelas chaves sem parar (Hermite com inclinação de Catmull). laco = duração, se fecha em círculo."""
    t = np.asarray(t, float); T = np.array([c[0] for c in chaves], float); V = np.array([c[1] for c in chaves], float)
    if laco:
        t = np.mod(t, laco); n = len(T)
        T = np.concatenate([T - laco, T, T + laco]); V = np.concatenate([V, V, V])
    m = np.zeros_like(V)
    if len(V) > 2: m[1:-1] = (V[2:] - V[:-2]) / (T[2:] - T[:-2])
    i = np.clip(np.searchsorted(T, t, "right") - 1, 0, len(T) - 2)
    h = T[i + 1] - T[i]; u = np.clip((t - T[i]) / h, 0, 1); u2, u3 = u * u, u * u * u
    return (2 * u3 - 3 * u2 + 1) * V[i] + (u3 - 2 * u2 + u) * h * m[i] + (-2 * u3 + 3 * u2) * V[i + 1] + (u3 - u2) * h * m[i + 1]

def onda(t, D, n=1, fase=0.0, pico=1.0):
    """Seno que fecha no laço D, n voltas; fase em voltas (0,25 = um quarto atrasado). pico > 1 deixa a crista mais afiada."""
    s = np.sin(2 * np.pi * (n * np.asarray(t) / D - fase))
    return s if pico == 1 else np.sign(s) * np.abs(s) ** pico

def pulso(t, c, l):
    """Um morrinho suave de altura 1 com centro c e meia largura l."""
    u = np.clip(1 - np.abs(np.asarray(t) - c) / l, 0, 1); return u * u * (3 - 2 * u)

def pulso_laco(t, c, l, D):
    return pulso(t, c, l) + pulso(t, c - D, l) + pulso(t, c + D, l)

def treme(t, f, de, ate, amp=1.0, fase=0.0, some=.25):
    """Tremida de f voltas por segundo entre de e ate, que entra depressa e some no fim."""
    t = np.asarray(t); L = max(1e-6, ate - de); u = (t - de) / L
    e = np.clip(u / .12, 0, 1) * np.clip((1 - u) / some, 0, 1)
    return np.where((u > 0) & (u < 1), e, 0) * amp * np.sin(2 * np.pi * (f * (t - de) - fase))

def mole(t, x, atraso):
    """x com atraso em segundos (o que vem depois chega depois)."""
    t = np.asarray(t); return np.interp(t - atraso, t, x)
