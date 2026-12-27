"""A matéria de cada voz: brasa, água, pedra, cristal, madeira, engrenagem... Tudo feito de conta; nenhum som gravado de ninguém.

Cada função devolve um som novo (um vetor), do tamanho pedido ou do tamanho natural dele. Quem mistura é voz.py.
"""
import numpy as np

from ave import TAXA, curva, tempo


def chiado(n, faixas, sorte):
    """Sopro de cor: ruído que só existe em volta destas alturas. faixas: lista de (centro em Hz, largura em oitavas, peso)."""
    n = max(int(n), 16)
    ruido = np.fft.rfft(sorte.standard_normal(n)); f = np.maximum(np.fft.rfftfreq(n, 1 / TAXA), 1)
    molde = sum(p * np.exp(-0.5 * (np.log2(f / c) / l) ** 2) for c, l, p in faixas)
    som = np.fft.irfft(ruido * molde, n)
    return som / (np.sqrt(np.mean(som ** 2)) + 1e-9)


def somar(som, pedaco, onde):
    """Põe um pedaço em cima do som, a partir deste instante; o que passa do fim se perde."""
    i = int(onde * TAXA)
    if i >= len(som) or i + len(pedaco) <= 0: return som
    a = max(0, -i); fim = min(len(som), i + len(pedaco))
    som[max(i, 0):fim] += pedaco[a:a + fim - max(i, 0)]
    return som


def batida(corpos, some, sorte, estalo=0.3, dura=None):
    """Uma pancadinha: corpos que vibram e se calam. corpos: lista de (Hz, peso); some: em quantos segundos cai a 1/e."""
    t = tempo(dura or some * 7)
    som = sum(p * np.sin(2 * np.pi * f * t + i) * np.exp(-t / (some * (corpos[0][0] / f) ** 0.5)) for i, (f, p) in enumerate(corpos))
    n = min(len(t), int(0.012 * TAXA))
    som[:n] += estalo * chiado(n, [(corpos[0][0] * 2.2, 0.8, 1)], sorte) * np.exp(-np.arange(n) / (0.003 * TAXA))
    som[:44] *= np.linspace(0, 1, 44)
    return som


def sino(altura, dura, parciais=((1, 1, 1), (2.76, 0.5, 0.6), (5.4, 0.22, 0.35)), some=0.5):
    """Metal ou vidro. parciais: (quantas vezes a altura, peso, quanto dura em relação ao primeiro)."""
    t = tempo(dura)
    som = sum(p * np.sin(2 * np.pi * altura * k * t + 0.4 * i) * np.exp(-t / (some * d)) for i, (k, p, d) in enumerate(parciais) if altura * k < 9000)
    som[:66] *= np.linspace(0, 1, 66)
    return som


CRISTAL = ((1, 1, 1), (2.32, 0.45, 0.7), (4.25, 0.2, 0.45), (6.63, 0.08, 0.3))


def bolha(de, ate, dura, sorte):
    """Uma bolha que sobe: um assobio curto que corre para o agudo."""
    t = tempo(dura); u = t / dura
    f = de * (ate / de) ** (u ** 1.4)
    return np.sin(2 * np.pi * np.cumsum(f) / TAXA + sorte.uniform(0, 6)) * np.sin(np.pi * u ** 0.6) ** 2


def bolhas(dura, por_segundo, sorte, de=(320, 620), sobe=(1.6, 2.6), forca=None):
    """Borbulhar: bolhas à toa, umas maiores, outras menores."""
    som = np.zeros(int(dura * TAXA)); quando = sorte.uniform(0, 0.5 / por_segundo)
    while quando < dura - 0.03:
        f = sorte.uniform(*de); peso = sorte.uniform(0.35, 1) * (forca(quando) if forca else 1)
        somar(som, peso * bolha(f, f * sorte.uniform(*sobe), sorte.uniform(0.035, 0.075), sorte), quando)
        quando += sorte.exponential(1 / por_segundo)
    return som


def estalos(dura, por_segundo, sorte, cor=(1400, 3600), some=(0.002, 0.007), forca=None):
    """Brasa: estalinhos secos, nenhum no compasso."""
    som = np.zeros(int(dura * TAXA)); quando = sorte.exponential(0.6 / por_segundo)
    while quando < dura - 0.01:
        s = sorte.uniform(*some); n = int(s * 8 * TAXA)
        p = chiado(n, [(sorte.uniform(*cor), 0.35, 1)], sorte) * np.exp(-np.arange(n) / (s * TAXA)); p[:22] *= np.linspace(0, 1, 22)
        somar(som, p * sorte.uniform(0.25, 1) ** 1.5 * (forca(quando) if forca else 1), quando)
        quando += sorte.exponential(1 / por_segundo)
    return som


def roda_dentada(dura, ritmo, corpos, some, sorte, forca=None, solto=0.05, estalo=0.5):
    """Dentes, espinhos, catraca: a mesma batida muitas vezes. ritmo: batidas por segundo (número ou {instante: valor})."""
    som = np.zeros(int(dura * TAXA)); quando = 0.0
    while quando < dura - 0.005:
        k = sorte.uniform(1 - solto, 1 + solto)
        somar(som, batida([(f * k, p) for f, p in corpos], some, sorte, estalo) * sorte.uniform(0.75, 1) * (forca(quando) if forca else 1), quando)
        agora = ritmo if np.isscalar(ritmo) else float(curva(ritmo, np.array([quando]))[0])
        quando += sorte.uniform(1 - solto, 1 + solto) / agora
    return som


def rangido(dura, ritmo, corpos, sorte, forca=None):
    """Porta velha: agarra e solta cada vez mais depressa (ou mais devagar), dentro de uma caixa de madeira."""
    n = int(dura * TAXA); t = tempo(dura); passo = curva(ritmo, t) * (1 + 0.05 * np.interp(t, np.linspace(0, dura, max(4, int(dura * 40))), sorte.standard_normal(max(4, int(dura * 40)))))
    fase = np.cumsum(passo) / TAXA; solta = np.diff(np.floor(fase), prepend=0) > 0
    impulso = solta * sorte.uniform(0.6, 1, n); espectro = np.fft.rfft(impulso, 2 * n); f = np.maximum(np.fft.rfftfreq(2 * n, 1 / TAXA), 1)
    caixa = sum(p / (1 + 1j * q * (f / c - c / f)) for c, q, p in corpos)
    som = np.fft.irfft(espectro * caixa, 2 * n)[:n]; som = som / (np.sqrt(np.mean(som ** 2)) + 1e-9)
    return som * (forca(t) if forca else 1)


def eco(som, atraso, queda, vezes, abafa=0.0):
    """A mesma voz de volta, mais fraca e mais fosca a cada vez."""
    d = int(atraso * TAXA); saida = np.concatenate([som, np.zeros(d * vezes)]); agora = som
    for i in range(1, vezes + 1):
        agora = agora * queda
        if abafa:
            X = np.fft.rfft(agora); f = np.fft.rfftfreq(len(agora), 1 / TAXA); agora = np.fft.irfft(X / np.sqrt(1 + (f / abafa) ** 2), len(agora))
        saida[d * i:d * i + len(som)] += agora
    return saida


def longe(som, sala=0.5, molhado=0.3, fosco=2600, semente=9):
    """Um lugar em volta: a voz se espalha e demora a sumir."""
    sorte = np.random.default_rng(semente); n = int(sala * 2.2 * TAXA); t = np.arange(n) / TAXA
    r = sorte.standard_normal(n) * np.exp(-t / (sala / 2.6)); r[:int(0.012 * TAXA)] = 0
    m = len(som) + n; f = np.fft.rfftfreq(m, 1 / TAXA)
    R = np.fft.rfft(r, m) / np.sqrt(1 + (f / fosco) ** 4) * (f / (f + 180)); fica = np.fft.irfft(np.fft.rfft(som, m) * R, m)
    fica *= np.sqrt(np.mean(som ** 2) * len(som) / (np.sum(fica ** 2) + 1e-9))
    return np.concatenate([som, np.zeros(n)]) + molhado * fica


def trovao(dura, sorte, forca=None):
    """Um trovão longe, que rola: grave, sem susto."""
    n = int(dura * TAXA); t = tempo(dura)
    som = chiado(n, [(85, 0.7, 0.8), (170, 0.8, 0.8), (360, 0.8, 0.36)], sorte)
    rola = np.interp(t, np.linspace(0, dura, max(5, int(dura * 9))), sorte.uniform(0.35, 1, max(5, int(dura * 9))))
    return som * rola * (forca(t) if forca else 1)


def cortar_grave(som, de=90):
    f = np.fft.rfftfreq(len(som), 1 / TAXA); return np.fft.irfft(np.fft.rfft(som) * f ** 2 / (f ** 2 + de ** 2), len(som))


def amaciar(som, de=5200):
    """Tira a ponta que cansa o ouvido, sem deixar a voz abafada."""
    f = np.fft.rfftfreq(len(som), 1 / TAXA); return np.fft.irfft(np.fft.rfft(som) / np.sqrt(1 + (f / de) ** 6), len(som))
