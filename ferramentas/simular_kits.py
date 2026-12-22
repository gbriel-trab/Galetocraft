"""Duelos simulados com os KITS de golpes (balanceamento de 29/11).

Cada galeto usa o kit padrão do nível (os 4 golpes de nível mais alto já aprendidos + Concentração, como o indomado)
e as regras principais da Rinha: ordem por prioridade e Agilidade, esquiva, golpe adicional, Mira no Tronco (pressão e
ruptura), estados, climas/santuários, passivas (Chama Reencarnada, Maré de Refluxo, Simbiose Venenosa e, no "depois",
Fúria do Deserto e Dançarino dos Ventos) e os efeitos estruturados mais comuns dos golpes (poder condicional, golpes
múltiplos, recuo, dreno, bônus de dano, redutores, curas, estado garantido, climas).

Uso:
  python -I -X utf8 ferramentas/simular_kits.py              (depois: os dados atuais do jogo)
  python -I -X utf8 ferramentas/simular_kits.py --antes DIR  (compara com outra pasta de dados, ex.: a do commit anterior)

É uma aproximação para comparar números (Guarda neutra, mira sempre no Tronco, sem trocas); o jogo é a Rinha.java.
"""
import json
import math
import random
import statistics
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
DADOS = RAIZ / "galetocraft/src/main/resources/galetocraft_dados"
ESPECIES = ["pirococo", "cocorrego", "esporoco", "cocorak", "cocorion"]
ATR = {"ATAQUE_FISICO": "ataque_fisico", "ATAQUE_MAGICO": "ataque_magico", "DEFESA_FISICA": "defesa_fisica",
       "DEFESA_MAGICA": "defesa_magica", "VELOCIDADE": "velocidade"}


class Dados:
    def __init__(self, pasta, passivas_novas):
        ler = lambda n: json.loads((Path(pasta) / n).read_text(encoding="utf-8"))
        self.esp = {s["id"]: s for s in ler("especies.json")["especies"]}
        self.mat = ler("elementos.json")["matriz"]
        self.apr = ler("aprendizado.json")["especies"]
        self.sup = ler("suportes.json")["golpes"]
        self.atq = ler("ataques.json")["golpes"]
        self.campos = ler("campos.json")["campos"]
        self.passivas_novas = passivas_novas

    nivel = 50

    def kit(self, especie, nivel=None):
        nivel = nivel or self.nivel
        num = str(self.esp[especie]["numero"])
        l = [g for g in self.apr[num] if g["metodo"] == "nivel" and g["nivel"] <= nivel and g["id"] != "concentracao"]
        l.sort(key=lambda g: -g["nivel"])
        return l[:4]

    def mult(self, el, especie):
        if not el or el == "Neutro":
            return 1
        m = 1
        for e in self.esp[especie]["elementos"]:
            m *= self.mat.get(el, {}).get(e, 1)
        return m


class C:
    def __init__(self, d, especie, politica):
        self.d, self.id, self.politica = d, especie, politica
        self.b = d.esp[especie]["atributos_nivel_50"]
        self.hpmax = round(1.1 * self.b["hp"] + 20 + 10)
        self.hp, self.en = self.hpmax, 100
        self.est, self.venenos, self.press, self.romp, self.fin = None, 0, 0, 0, False
        self.renasceu, self.atm_bonus, self.discordia = False, 0, []
        self.mods = []  # dicts: dano, recebido, atr{}, acoes (0 = até sair), novo
        self.preso, self.carga, self.danca, self.atingido, self.enfraq = 0, None, False, False, 0
        self.golpes = d.kit(especie)
        self.usou = set()

    def atr(self, k):
        v = self.b[k]
        if k in ("ataque_fisico", "ataque_magico") and self.est == "Queimadura":
            v *= 0.8
        if k == "ataque_magico" and self.atm_bonus > 0:
            v *= 1.2
        if k in ("ataque_fisico", "ataque_magico") and self.discordia:
            v *= max(0.4, 1 - 0.2 * len(self.discordia))
        s = sum(m["atr"].get(k, 0) for m in self.mods)
        v *= 1 + max(-60, min(100, s)) / 100
        if self.romp > 0 and k in ("defesa_fisica", "defesa_magica"):
            v *= 0.7
        if k == "velocidade" and self.est == "Paralisia" and self.d.passivas_novas:
            v *= 0.75
        return max(1, v)

    def dano_mod(self):
        return max(-60, min(100, sum(m["dano"] for m in self.mods)))

    def recebido(self, fis):
        return max(-60, min(50, sum(m["recebido"] for m in self.mods if m["cat"] in (None, "fisico" if fis else "magico"))))

    def contar(self):
        self.atm_bonus = max(0, self.atm_bonus - 1)
        self.preso = max(0, self.preso - 1)
        self.discordia = [n - 1 for n in self.discordia if n > 1]
        novos = []
        for m in self.mods:
            if m["novo"]:
                m["novo"] = False
                novos.append(m)
            elif m["acoes"] == 0 or m["acoes"] > 1:
                if m["acoes"] > 1:
                    m["acoes"] -= 1
                novos.append(m)
        self.mods = novos
        self.atingido = False


class Rinha:
    def __init__(self, d):
        self.d, self.clima, self.sant, self.rc, self.rs = d, None, None, 0, 0

    def ativo(self, c):
        return c in (self.clima, self.sant)

    def invocar(self, cid, r=0):
        if self.d.campos[cid]["tipo"] == "clima":
            self.clima, self.rc = cid, r or self.d.campos[cid]["rodadas"]
        else:
            self.sant, self.rs = cid, r or self.d.campos[cid]["rodadas"]

    def bonus(self, el):
        return sum(self.d.campos[c]["dano_por_elemento_do_golpe"].get(el, 0) for c in (self.clima, self.sant) if c)

    def cond(self, se, u, a):
        for k, v in (se or {}).items():
            ok = {"clima": lambda: self.ativo(v), "santuario": lambda: self.ativo(v), "sem_clima": lambda: not self.ativo(v),
                  "alvo_estado": lambda: a.est == v, "usuario_estado": lambda: u.est == v,
                  "usuario_renasceu": lambda: u.renasceu, "usuario_atingido": lambda: u.atingido,
                  "alvo_vigor_menor": lambda: a.hp < a.hpmax * v, "alvo_mais_folego": lambda: a.en > u.en,
                  "alvo_energia_maior": lambda: a.en > v, "alvo_energia_menor": lambda: a.en < v,
                  "velocidade_razao": lambda: u.atr("velocidade") >= v * a.atr("velocidade"),
                  "velocidade": lambda: (u.atr("velocidade") > a.atr("velocidade")) == (v == "maior"),
                  "alvo_preso": lambda: a.preso > 0,
                  "nao": lambda: not self.cond(v, u, a)}.get(k, lambda: False)()
            if not ok:
                return False
        return True

    def poder(self, g, u, a):
        r = self.d.atq.get(g["id"], {})
        for p in r.get("poder_se", []):
            if self.cond(p["se"], u, a):
                return p["poder"]
        n = g.get("efeito_nucleo") or {}
        if "poder_contra_alvo_preso" in n and a.preso > 0:
            return n["poder_contra_alvo_preso"]
        if "condicao_para_poder_maximo" in n:
            c = n["condicao_para_poder_maximo"]
            return c["poder_quando_atendida"] if u.atr("velocidade") >= c["multiplicador_velocidade_adversario"] * a.atr("velocidade") \
                else c["poder_quando_nao_atendida"]
        return g["poder"] or 0

    # ---------------------------------------------------------------- dano esperado (para a escolha)
    def esperado(self, g, u, a):
        if not g["poder"] or g["categoria"] not in ("fisico", "magico"):
            return 0
        fis = g["categoria"] == "fisico"
        r = self.d.atq.get(g["id"], {})
        n = g.get("efeito_nucleo") or {}
        A = u.atr("defesa_fisica") * r.get("usa_defesa", n.get("fracao_defesa_fisica_para_calculo_ataque", 1)) \
            if ("usa_defesa" in r or n.get("usa_defesa_fisica_em_vez_de_ataque_fisico")) else u.atr("ataque_fisico" if fis else "ataque_magico")
        D = a.atr("defesa_fisica" if fis else "defesa_magica")
        hits = r.get("acertos", 1) if "sequencia" not in r else sum(math.prod(r["sequencia"][:i + 1]) for i in range(len(r["sequencia"])))
        v = 1.2 * self.poder(g, u, a) * A / (A + 1.5 * D) * self.d.mult(g["elemento"], a.id) * hits * (1 + self.bonus(g["elemento"]))
        return v * (1 + (g.get("chance_estado") or 0) * 0.5 * (a.est is None))

    # ---------------------------------------------------------------- escolha
    def escolher(self, u, a):
        pode = [g for g in u.golpes if (g["energia"] or 0) <= u.en]
        if u.politica == "setup":
            for g in pode:
                s = self.d.sup.get(g["id"])
                if s and g["id"] not in u.usou and not s.get("exige") and any(e["tipo"] in ("mod", "campo", "estado") for e in s["efeitos"]):
                    ofensivo = any(e["tipo"] == "mod" and e.get("alvo") == "proprio" and (e.get("dano", 0) > 0 or
                                   e.get("atributos", {}).get("ATAQUE_FISICO", 0) > 0 or e.get("atributos", {}).get("ATAQUE_MAGICO", 0) > 0)
                                   for e in s["efeitos"])
                    estado = any(e["tipo"] == "estado" for e in s["efeitos"]) and a.est is None
                    if (ofensivo and u.hp > 0.6 * u.hpmax) or estado:
                        return g
        melhor = max(pode, key=lambda g: self.esperado(g, u, a), default=None)
        if melhor is None or self.esperado(melhor, u, a) <= 0:
            if any(g["categoria"] == "cura" for g in pode) and u.hp < 0.4 * u.hpmax:
                return next(g for g in pode if g["categoria"] == "cura")
            return {"id": "concentracao", "energia": 0, "categoria": "suporte", "poder": None}
        return melhor

    def prioridade(self, g):
        return bool(self.d.atq.get(g["id"], {}).get("prioridade") or self.d.sup.get(g["id"], {}).get("prioridade"))

    # ---------------------------------------------------------------- execução
    def executar(self, u, a, g):
        if u.hp <= 0 or a.hp <= 0:
            return
        if u.est == "Paralisia" and random.random() < 0.2:
            return
        u.en -= g["energia"] or 0
        if u.est == "Tontura" and g["id"] != "concentracao" and random.random() < 0.3:
            if g.get("poder") and g["categoria"] in ("fisico", "magico"):
                u.hp -= math.ceil(0.5 * self.esperado(g, u, u) / max(1, self.d.mult(g["elemento"], u.id)))
            u.contar()
            return
        u.usou.add(g["id"])
        try:
            if g["id"] == "concentracao":
                u.en = min(100, u.en + 35)
                if u.est and random.random() < 0.4:
                    u.est = None
            elif g["id"] == "jardim_da_discordia":
                if len(a.discordia) < 3:
                    a.discordia.append(3)
                self.estado(a, "Envenenamento", 0.3)
            elif g.get("poder") and g["categoria"] in ("fisico", "magico"):
                self.atacar(u, a, g)
            else:
                self.suporte(u, a, g)
        finally:
            n = g.get("efeito_nucleo") or {}
            r = self.d.atq.get(g["id"], {})
            if "invoca" in r:
                self.invocar(r["invoca"]["campo"], r["invoca"].get("rodadas", 0))
            elif "environment_invocation" in n:
                self.invocar(n["environment_invocation"]["field_id"])
            u.contar()

    def evento(self, tipo, quem, valor=0):
        """Gancho para o simulador da Torcida (simular_torcida.py): esquiva, estado, acerto, inédito."""

    def extra_dano(self, u, g):
        """Gancho: multiplicador extra de dano do golpe (Embalo da Torcida)."""
        return 1.0

    def pode_esquivar(self, u):
        """Gancho: o golpe de u pode ser esquivado? (o golpe embalado não pode)"""
        return True

    def estado(self, a, est, chance):
        if a.hp > 0 and a.est is None and random.random() < chance:
            a.est, a.venenos = est, 0
            self.evento("estado", a)

    def suporte(self, u, a, g):
        s = self.d.sup.get(g["id"])
        if g["categoria"] == "cura" and not s:
            u.hp = min(u.hpmax, u.hp + math.ceil(u.hpmax * 0.25))
            return
        if not s:
            return
        for e in s["efeitos"]:
            t = e["tipo"]
            if t == "campo":
                self.invocar(e["campo"], e.get("rodadas", 0))
            elif t == "mod":
                quem = u if e["alvo"] == "proprio" else a
                if e["alvo"] == "alvo" and random.random() < 0.075:
                    continue
                quem.mods = [m for m in quem.mods if m["fonte"] != g["id"]]
                quem.mods.append({"fonte": g["id"], "dano": e.get("dano", 0), "recebido": e.get("recebido", 0),
                                  "cat": e.get("recebido_categoria"), "atr": {ATR[k]: v for k, v in e.get("atributos", {}).items()},
                                  "acoes": e.get("acoes", 0), "novo": quem is u})
                if e.get("carga"):
                    u.carga = (e["carga"], e.get("carga_categoria"))
            elif t == "cura" and e["alvo"] in ("proprio", "aliado"):
                f = e["fracao"]
                if any(self.ativo(c) for c in e.get("sob", [])):
                    f = e["fracao_sob"]
                u.hp = min(u.hpmax, u.hp + math.ceil(u.hpmax * f))
            elif t == "estado":
                if random.random() >= 0.075:
                    self.estado(a, e["estado"], e.get("chance", 1))
            elif t == "enfraquece":
                a.enfraq = e["pct"]

    def atacar(self, u, a, g):
        d, r, n = self.d, self.d.atq.get(g["id"], {}), g.get("efeito_nucleo") or {}
        fis = g["categoria"] == "fisico"
        usa_def = "usa_defesa" in r or n.get("usa_defesa_fisica_em_vez_de_ataque_fisico")
        A = u.atr("defesa_fisica") * r.get("usa_defesa", n.get("fracao_defesa_fisica_para_calculo_ataque", 1)) if usa_def \
            else u.atr("ataque_fisico" if fis else "ataque_magico")
        D = a.atr("defesa_fisica" if fis else "defesa_magica")
        va, vd = u.atr("velocidade"), a.atr("velocidade")
        mult = d.mult(g["elemento"], a.id)
        cocorion = u.id == "cocorion" and d.passivas_novas
        if "sequencia" in r:
            chances, frac = r["sequencia"], [1.0] * len(r["sequencia"])
        elif "acertos" in r or ("acertos_se" in r and self.cond(r["acertos_se"]["se"], u, a)):
            ac = r if "acertos" in r else r["acertos_se"]
            chances = [1.0] * ac["acertos"]
            frac = [1.0] + [ac.get("fracao_segundo", 1.0)] * (ac["acertos"] - 1)
        else:
            seg = va > vd and random.random() * 100 < min(50, max(15, 100 * (va - vd) / (va + vd)))
            if not seg and n.get("possui_chance_intrinseca_segundo_golpe"):
                seg = random.random() < n.get("chance_intrinseca", 0)
            chances = [1.0, 1.0] if seg else [1.0]
            frac = [1.0, 0.75 if cocorion else 0.5]
        poder = self.poder(g, u, a)
        furia = 0
        if fis and u.id == "cocorak" and d.passivas_novas:
            u.hp -= max(0, min(u.hp - 1, math.ceil(0.1 * u.hpmax)))
            furia = 0.4 if self.clima == "tempestade_areia" else 0.3
        vperd = r.get("vigor_perdido", 0) * (1 - u.hp / u.hpmax)
        carga = 0
        if u.carga and (u.carga[1] in (None, "fisico" if fis else "magico")):
            carga, u.carga = u.carga[0], None
        extra = sum(x["pct"] for x in r.get("dano_extra", []) if self.cond(x.get("se"), u, a))
        if "bonus_dano_se_queimado" in n and a.est == "Queimadura":
            extra += 100 * n["bonus_dano_se_queimado"]
        total, acertou = 0, False
        for h, ch in enumerate(chances):
            if a.hp <= 0 or (h > 0 and random.random() >= ch):
                break
            esq = self.pode_esquivar(u) and random.random() * 100 < min(10, max(5, 7.5 + 5 * (vd - va) / (vd + va)))
            if not esq and self.pode_esquivar(u) and a.id == "cocorion" and d.passivas_novas and random.random() < 0.25:
                esq = True
            if esq:
                if a.id == "cocorion" and d.passivas_novas:
                    a.danca = True
                self.evento("esquiva", a)
                break
            dano = math.ceil(1.2 * math.floor(poder * frac[h]) * A / (A + 1.5 * D))
            dano = math.ceil(dano * mult) * (1 + self.bonus(g["elemento"])) * (1 + extra / 100) * (1 + furia) * (1 + vperd / 100)
            dano *= (1 + carga / 100) * (1 + u.dano_mod() / 100) * (1 + a.recebido(fis) / 100) * self.extra_dano(u, g)
            if fis and u.danca:
                u.danca = False
                dano *= 1.2
            if u.enfraq:
                dano *= 1 - u.enfraq / 100
            if a.romp > 0 and a.fin:
                dano *= 1.25
                a.fin = False
            elif a.press >= 50:
                dano *= 1.15
            if a.id == "cocorrego":
                dano *= 0.9
            dano = min(a.hp, max(1, math.ceil(dano)))
            a.hp -= dano
            a.atingido = True
            total += dano
            acertou = True
            if a.romp == 0:
                a.press = min(100, a.press + min(65, round((18 + 200 * dano / a.hpmax) * 0.55) + r.get("pressao_extra", 0)))
        u.enfraq = 0
        if not acertou:
            return
        self.evento("acerto", u, (total, mult, a))
        if r.get("recuo"):
            u.hp -= max(0, min(u.hp - 1, math.ceil(total * r["recuo"])))
        if r.get("dreno"):
            u.hp = min(u.hpmax, u.hp + math.ceil(total * r["dreno"]))
        if n.get("bloqueia_troca_voluntaria") and a.preso == 0:
            a.preso = n.get("duracao_oportunidades_acao_alvo", 2)
        for e in r.get("apos_dano", []):
            if not self.cond(e.get("se"), u, a) or random.random() >= e.get("chance", 1):
                continue
            if e["tipo"] == "mod":
                quem = u if e["alvo"] == "proprio" else a
                quem.mods = [m for m in quem.mods if m["fonte"] != g["id"]]
                quem.mods.append({"fonte": g["id"], "dano": e.get("dano", 0), "recebido": e.get("recebido", 0), "cat": None,
                                  "atr": {ATR[k]: v for k, v in e.get("atributos", {}).items()}, "acoes": e.get("acoes", 0),
                                  "novo": quem is u})
            elif e["tipo"] == "energia":
                quem = u if e["alvo"] == "proprio" else a
                quem.en = max(0, min(100, quem.en + e["quanto"]))
            elif e["tipo"] == "prender":
                a.preso = max(a.preso, e["acoes"])
            elif e["tipo"] == "enfraquece":
                a.enfraq = e["pct"]
        if a.hp > 0:
            if a.press >= 100 and a.romp == 0:
                a.romp, a.fin = 2, True
            est, chance = g.get("estado"), g.get("chance_estado") or 0
            for x in r.get("estado_regras", []):
                if self.cond(x.get("se"), u, a):
                    est, chance = x.get("estado", est), x["chance"]
                    break
            if est:
                self.estado(a, est, chance)
            if a.id == "cocorrego":
                a.en = min(100, a.en + 20)

    def chama(self, c):
        if c.hp <= 0 and c.id == "pirococo" and not c.renasceu:
            c.renasceu, c.hp, c.est, c.atm_bonus = True, math.ceil(0.15 * c.hpmax), None, 3

    def fim(self, cs):
        for c in cs:
            if c.hp <= 0:
                continue
            outro = cs[1] if c is cs[0] else cs[0]
            if c.est == "Queimadura":
                c.hp -= math.ceil(c.hpmax / 12)
            elif c.est == "Envenenamento":
                c.venenos += 1
                c.hp -= math.ceil(c.hpmax * 0.1 * min(3, 1 + (c.venenos - 1) // 2))
                if outro.id == "esporoco" and outro.hp > 0:
                    outro.hp = min(outro.hpmax, outro.hp + math.ceil(0.1 * outro.hpmax))
            self.chama(c)
            if c.romp > 0:
                c.romp -= 1
                if c.romp == 0:
                    c.press, c.fin = 0, False
        for c in cs:
            if c.hp > 0:
                d = self.d.campos
                for cid in (self.clima, self.sant):
                    if cid:
                        f = sum(v for el, v in d[cid]["cura_fim_rodada_por_elemento"].items() if el in self.d.esp[c.id]["elementos"])
                        c.hp = min(c.hpmax, c.hp + math.ceil(c.hpmax * f))
                c.en = max(0, min(100, c.en + (-20 if c.est == "Afogamento" else 20)))
        if self.clima:
            self.rc -= 1
            if self.rc <= 0:
                self.clima = None
        if self.sant:
            self.rs -= 1
            if self.rs <= 0:
                self.sant = None


def duelo(d, a, b, pa, pb):
    x, y, r = C(d, a, pa), C(d, b, pb), Rinha(d)
    rodadas = 0
    while x.hp > 0 and y.hp > 0 and rodadas < 40:
        rodadas += 1
        gx, gy = r.escolher(x, y), r.escolher(y, x)
        px, py = r.prioridade(gx), r.prioridade(gy)
        vx, vy = x.atr("velocidade"), y.atr("velocidade")
        xp = px if px != py else (vx > vy or (vx == vy and random.random() < 0.5))
        for u, v, g in ([(x, y, gx), (y, x, gy)] if xp else [(y, x, gy), (x, y, gx)]):
            r.executar(u, v, g)
            r.chama(v)
            r.chama(u)
        r.fim((x, y))
    return rodadas, x.hp > 0


def tabela(d, pol, n):
    res = {}
    for a in ESPECIES:
        for b in ESPECIES:
            rs, ws = [], 0
            for _ in range(n):
                k, w = duelo(d, a, b, pol, pol)
                rs.append(k)
                ws += w
            res[a, b] = (statistics.mean(rs), ws / n)
    return res


def mostrar(titulo, res):
    print(titulo)
    print(" " * 11 + "".join(f"{b[:9]:>12}" for b in ESPECIES))
    for a in ESPECIES:
        print(f"{a[:10]:<11}" + "".join(f"{res[a, b][0]:5.1f}r {res[a, b][1] * 100:3.0f}%" for b in ESPECIES))
    rod = [v[0] for v in res.values()]
    print(f"  rodadas: mediana {statistics.median(rod):.1f}, máx {max(rod):.1f}; vitórias de cada um (média contra os 5): "
          + ", ".join(f"{a} {statistics.mean(res[a, b][1] for b in ESPECIES) * 100:.0f}%" for a in ESPECIES))


if __name__ == "__main__":
    random.seed(29)
    n = 400
    nivel = int(sys.argv[sys.argv.index("--nivel") + 1]) if "--nivel" in sys.argv else 50
    if "--antes" in sys.argv:
        antes = Dados(sys.argv[sys.argv.index("--antes") + 1], passivas_novas=False)
        antes.nivel = nivel
        mostrar(f"ANTES (kit padrão do nível {nivel}, golpes e passivas de antes):", tabela(antes, "ataque", n))
    depois = Dados(DADOS, passivas_novas=True)
    depois.nivel = nivel
    mostrar("DEPOIS (só ataques):", tabela(depois, "ataque", n))
    mostrar("DEPOIS (com suportes: bônus no 1º turno e estado garantido):", tabela(depois, "setup", n))
