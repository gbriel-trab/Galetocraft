"""O que os três de capa põem a mais nos gestos do dia a dia. Cantar, bocejar, dar a nota, sacudir as penas e se exibir são iguais para todos os
galetos no pescoço e no peito; aqui entra o resto do corpo: o pano que enche, a pinça que estala, as foices do rabo em leque, as asas de brasa que se
abrem. Os somados só levam a diferença: nada de mar nem de fumaça neles, só osso."""
import numpy as np
from curvas import K, treme
from palco import Palco

A_MAIS = {}

def mais(id_, *clipes):
    def f(fn):
        for n in clipes: A_MAIS.setdefault(id_, {})[n] = fn
        return fn
    return f

def com(id_, n, faz):
    """O clipe de sempre, com o que este galeto põe a mais nele."""
    fn = A_MAIS.get(id_, {}).get(n)
    if not fn: return faz
    def f(e, j):
        c = faz(e, j); a = Palco.__new__(Palco); a.c, a.t, a.e = c, c.t, e; fn(a); c.desvia = c.desvia and not c.soma; return c      # somado: o chão é o da pose de baixo, não o desta
    return f

def asa(a, k, canal, *chaves):
    for q in k: a.c.a[q][canal] += K(a.t, [(0, 0), *chaves])
    return a

# ---------------------------------------------------------------- o capitão: a capa enche, a onda das costas se arma e a pinça acompanha com um estalo
@mais("abissario", "cantar")
def _(a):
    a.pano((.34, -6), (.6, 40, "volta"), (1.34, 30), (1.62, -5), (1.96, 0)).garra((.34, 0), (.58, .9, "volta"), (1.34, 1), (1.46, -.25, "tiro"), (1.66, 0)).osso("onda", "pit", (.34, 9), (.62, -13, "volta"), (1.34, -15), (1.64, 6), (1.97, 0)).osso("barra", "pit", (.4, 0), (.74, 24), (1.36, 22), (1.72, 0))
    asa(a, "d", "abre", (.34, -5), (.6, 44, "volta"), (1.34, 48, "lin"), (1.64, 3), (1.96, 0)); asa(a, "d", "leque", (.34, -2), (.64, 13, "volta"), (1.34, 14), (1.66, 0)); asa(a, "e", "abre", (.34, -2), (.6, 30, "volta"), (1.34, 34, "lin"), (1.62, 3), (1.96, 0))
@mais("abissario", "bocejar")      # a pinça boceja junto com o bico, e se fecha de susto
def _(a):
    a.garra((.5, .15), (.98, 1.05), (1.44, 1.1), (1.64, -.25, "tiro"), (1.95, 0)).pano((.5, 2), (1.0, 14), (1.45, 12), (1.76, -4), (2.16, 0)).osso("onda", "pit", (.95, -6), (1.45, -7), (1.8, 4), (2.16, 0))
    asa(a, "e", "abre", (.5, 4), (1.0, 26), (1.45, 28), (1.74, 0), (2.16, 0)); asa(a, "d", "abre", (.5, 3), (1.05, 24), (1.45, 25), (1.78, -2), (2.16, 0)); asa(a, "d", "leque", (.6, 0), (1.1, 11), (1.5, 11), (1.85, 0))
@mais("abissario", "nota")         # marca o compasso com a pinça, como castanhola
def _(a):
    a.garra((.18, .8), (.34, -.25, "tiro"), (.48, .75), (.6, -.25, "tiro"), (.74, .75), (.86, -.25, "tiro"), (1.1, 0)).pano((.16, -3), (.38, 20, "volta"), (.82, 14), (1.16, 0)).osso("barra", "pit", (.2, 0), (.5, 20), (.86, 16), (1.14, 0))
    asa(a, "e", "abre", (.16, 0), (.34, 30, "volta"), (.84, 30), (1.16, 0)); asa(a, "d", "abre", (.16, -3), (.36, 24, "volta"), (.82, 22), (1.16, 0)); asa(a, "d", "leque", (.38, 9), (.82, 8), (1.16, 0))
@mais("abissario", "sacudir")      # cachorro molhado: a capa chicoteia, a onda espirra
def _(a):
    t = a.t; a.mar((.3, .95, .2), (.6, 1.22, 1), (1.05, 1.2, 1), (1.45, 1, 0)).pano((.28, 8), (.98, 20), (1.18, -6, "sai"), (1.48, 0)).garra((.4, .3), (1.0, .3), (1.16, -.25, "tiro"), (1.4, 0))
    a.c.mais("capa", rol=13 * treme(t, 4.6, .36, 1.14)); a.c.mais("barra", rol=17 * treme(t, 4.6, .44, 1.26, fase=.25)); a.c.mais("onda", rol=11 * treme(t, 4.6, .46, 1.26, fase=.15))
    for k, s in (("d", 1), ("e", -1)): a.c.a[k]["abre"] += K(t, [(0, 0), (.3, 4), (.55, 26), (1.0, 24), (1.18, 0, "sai"), (1.5, 0)]) + 9 * treme(t, 6, .4, 1.1, fase=.25 * s)
@mais("abissario", "exibir")
def _(a): a.pano((.24, 20), (.52, 44), (1.2, 40), (1.56, 36), (1.79, 0)).osso("barra", "pit", (.3, 10), (.5, 14), (1.2, 14), (1.56, 8), (1.79, 0)).garra((.3, .2), (.46, 1), (.72, -.25, "tiro"), (.88, 1), (1.14, -.25, "tiro"), (1.5, 0)).mar((.3, .88, .1), (.52, 1.4, 1, "volta"), (1.2, 1.25, .7), (1.74, 1, 0))

# ---------------------------------------------------------------- o cavaleiro: as foices do rabo abrem em leque, a lâmina se ergue de lado e a asa caída treme com a voz
@mais("vesperon", "cantar")
def _(a):
    a.pano((.34, -6), (.62, 36, "volta"), (1.34, 28), (1.64, -4), (1.96, 0)).foices((.34, -5), (.62, 34, "volta"), (1.34, 38), (1.68, 2), (1.96, 0))
    asa(a, "d", "abre", (.34, -3), (.62, 26, "volta"), (1.34, 29, "lin"), (1.64, 2), (1.96, 0)); asa(a, "e", "abre", (.4, 0), (.74, 44, "volta"), (1.36, 50), (1.76, -3), (1.96, 0)); a.c.a["e"]["abre"] += 7 * treme(a.t, 9, .66, 1.5)
@mais("vesperon", "bocejar")
def _(a):
    a.foices((.5, 2), (1.0, 20), (1.45, 22), (1.78, -4), (2.16, 0)).pano((.5, 2), (1.05, 15), (1.5, 12), (1.82, -4), (2.16, 0)); asa(a, "d", "abre", (.5, 2), (1.02, 20), (1.45, 22), (1.76, -2), (2.16, 0)); asa(a, "e", "abre", (.6, 0), (1.15, 34), (1.5, 30), (1.9, -4), (2.16, 0))
@mais("vesperon", "nota")
def _(a):
    a.foices((.16, -4), (.38, 26, "volta"), (.82, 22), (1.16, 0)).pano((.16, -3), (.38, 20, "volta"), (.84, 14), (1.16, 0)); asa(a, "d", "abre", (.16, -2), (.36, 18, "volta"), (.82, 16), (1.16, 0)); asa(a, "e", "abre", (.2, 0), (.46, 32, "volta"), (.86, 26), (1.16, 0))
@mais("vesperon", "sacudir")       # a fumaça sai da asa caída como pó de capa velha
def _(a):
    t = a.t; a.fumo((.3, 1), (.62, 1.9), (1.05, 1.7), (1.48, 1)).acorda((.3, 0), (.5, .7), (1.05, .7), (1.35, 0)).pano((.28, 7), (.98, 18), (1.18, -6, "sai"), (1.48, 0)).foices((.3, 4), (.7, 20), (1.05, 22), (1.24, -4, "sai"), (1.48, 0))
    a.c.mais("capa", rol=12 * treme(t, 4.6, .36, 1.14)); a.c.mais("franjas", rol=16 * treme(t, 4.6, .44, 1.26, fase=.25))
    for k, s in (("d", .6), ("e", -1)): a.c.a[k]["abre"] += abs(s) * K(t, [(0, 0), (.3, 4), (.55, 24), (1.0, 22), (1.18, 0, "sai"), (1.5, 0)]) + 9 * s * treme(t, 5.5, .4, 1.1)
@mais("vesperon", "exibir")
def _(a): a.pano((.3, -6), (.52, 44, "volta"), (1.14, 32), (1.5, -3), (1.78, 0)).foices((.3, -6), (.52, 36, "volta"), (1.2, 32), (1.5, 2), (1.78, 0)).acorda((.3, 0), (.5, .8), (1.2, .8), (1.5, 0))

# ---------------------------------------------------------------- a fênix: a capa é asa; cantando, ela se abre palmo a palmo e mostra a brasa do peito
@mais("pirococo", "cantar")
def _(a):
    asa(a, "de", "abre", (.34, -3), (.62, 50, "volta"), (1.34, 58, "lin"), (1.66, 3), (1.96, 0)); asa(a, "de", "leque", (.34, -3), (.66, 9, "volta"), (1.34, 11), (1.68, 0)); asa(a, "de", "frente", (.34, 5), (.62, -6), (1.34, -7), (1.66, 2), (1.96, 0)); a.c.sopro = a.c.sopro + K(a.t, [(0, 0), (.6, 1.6), (1.4, 1.8), (1.9, 0)])
@mais("pirococo", "bocejar")       # uma asa se espreguiça de cada vez
def _(a):
    asa(a, "d", "abre", (.4, 2), (.86, 46), (1.2, 48), (1.56, 2), (2.16, 0)); asa(a, "d", "leque", (.5, 0), (.95, 11), (1.25, 11), (1.6, 0)); asa(a, "e", "abre", (.7, 1), (1.22, 42), (1.5, 44), (1.84, 0), (2.16, 0)); asa(a, "e", "leque", (.8, 0), (1.3, 11), (1.54, 10), (1.9, 0))
@mais("pirococo", "nota")
def _(a): asa(a, "de", "abre", (.16, -2), (.38, 34, "volta"), (.82, 32), (1.16, 0)); asa(a, "de", "leque", (.16, -2), (.42, 8, "volta"), (.84, 7), (1.16, 0))
@mais("pirococo", "sacudir")
def _(a):
    t = a.t
    for k, s in (("d", 1), ("e", -1)): a.c.a[k]["abre"] += K(t, [(0, 0), (.3, 5), (.56, 34), (1.0, 32), (1.18, 0, "sai"), (1.5, 0)]) + 11 * treme(t, 5.6, .4, 1.12, fase=.2 * s); a.c.a[k]["leque"] += K(t, [(0, 0), (.4, 2), (.6, 12), (1.0, 12), (1.2, -3, "sai"), (1.48, 0)])
    a.c.sopro = a.c.sopro + K(t, [(0, 0), (.5, 2.4), (1.1, 2.0), (1.48, 0)])
