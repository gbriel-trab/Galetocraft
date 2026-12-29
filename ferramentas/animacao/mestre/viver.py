"""Os movimentos do dia a dia: parado, andar, correr, dormir, ciscar, cantar..."""
import numpy as np
from curvas import K, F, onda, pulso, pulso_laco, treme

def passada(c, j, S, T, beta, alto, puxa=62, fora=0.0):
    """Os dois pés de um ciclo: apoio em velocidade constante (não patina), pé que sobe dobrado e pousa aberto."""
    for k, fase in (("d", 0.0), ("e", .5)):
        f = (c.t / T + fase) % 1.0; f[-1] = f[0]
        ap = f < beta; u = np.clip((f - beta) / (1 - beta), 0, 1); m = -S / beta * (1 - beta)
        vai = (2 * u**3 - 3 * u**2 + 1) * (-S / 2) + (u**3 - 2 * u**2 + u) * m + (-2 * u**3 + 3 * u**2) * (S / 2) + (u**3 - u**2) * m
        c.p[k]["z"] += np.where(ap, S / 2 - S * f / beta, vai)
        c.p[k]["y"] += np.where(ap, 0, alto * np.sin(np.pi * u ** .82) ** 1.15)
        b = beta; w = 1 - beta
        c.p[k]["pit"] += F(f, [(0, -13), (.05 * b, -5), (.12 * b, 0), (.5 * b, 0), (.76 * b, 2), (.92 * b, 20), (b, 38), (b + .2 * w, puxa), (b + .52 * w, puxa * .42), (b + .8 * w, -10), (b + .95 * w, -15)], laco=1.0)
        c.p[k]["x"] += fora * np.where(ap, 0, np.sin(np.pi * u)) - j.junta * 1.0
    return S / beta / T                                        # velocidade do chão, em L por segundo

def andar(e, j):
    T = j.t_andar; c = e.cena("walk", T, laco=True); f = c.t / T; S = j.passo; beta = .62
    v = passada(c, j, S, T, beta, j.alto, fora=.05)
    q = j.quica
    c.y += -.05 - .015 * j.peso + .045 * q * np.cos(4 * np.pi * (f - .335)) + .008 * q * np.cos(8 * np.pi * (f - .1))
    c.x += .085 * j.ginga * np.sin(2 * np.pi * (f - .05))
    c.rol += 4.2 * j.ginga * np.sin(2 * np.pi * (f - .03))
    c.yaw += -5.0 * j.reb * np.cos(2 * np.pi * f)
    c.pit += j.tronco + 1.8 * q * np.cos(4 * np.pi * (f - .1))
    c.pyaw += 6.5 * j.reb * np.cos(2 * np.pi * (f - .03)); c.prol += -2.4 * j.ginga * np.sin(2 * np.pi * (f - .07)); c.ppit += -1.5 * q * np.cos(4 * np.pi * (f - .16))
    # cabeça de galinha: empurra para a frente no duplo apoio e fica parada no ar enquanto o corpo passa por baixo
    amp = min(S / beta * .27 * e.L / e.cab_h, .2 * j.cabeceio); g = (2 * f) % 1; g[-1] = g[0]
    vai = F(g, [(.02, -.55), (.12, .25), (.22, .84), (.30, 1.0), (.36, .90), (.62, -.05), (.84, -.84), (.90, -1.0), (.96, -.88)], laco=1.0)
    c.cz += amp * vai; c.ppit += 2.6 * j.cabeceio * vai      # o peito leva parte: o pescoço não abre vão
    c.cy += -.05 * j.cabeceio * F(g, [(.0, .3), (.1, 1), (.26, 0), (.6, .1), (.9, 0)], laco=1.0)
    c.cpit += j.queixo + 5 * j.cabeceio * F(g, [(.0, .6), (.12, 1), (.3, -.6), (.6, 0), (.9, -.2)], laco=1.0)
    c.firme[:] = .93; c.firme_y[:] = .85
    for k, s in (("d", 1), ("e", -1)):
        c.a[k]["frente"] += j.braco * 9 * -s * np.cos(2 * np.pi * (f - .04)) + j.asa_tras * -6
        c.a[k]["abre"] += 2.5 + 2.2 * q * np.cos(4 * np.pi * (f - .22))
        c.a[k]["leque"] += 1.8 * q * np.cos(4 * np.pi * (f - .30))
    c.cauda += 2 + 3.2 * q * np.cos(4 * np.pi * (f - .20)); c.cauday += 7 * j.reb * np.cos(2 * np.pi * (f - .10)); c.caudar += 3 * j.ginga * np.sin(2 * np.pi * (f - .16))
    c.velocidade = v
    return c
