package br.galetocraft.client.foto;

import java.util.Arrays;
import java.util.Optional;
import java.util.Random;

import br.galetocraft.foto.Cena;
import br.galetocraft.foto.Foto;
import br.galetocraft.foto.Fundos;
import br.galetocraft.foto.Pose;
import org.jspecify.annotations.Nullable;

/**
 * O quarto escuro: junta a terra pintada, a figura do galeto e o que mais houver, e a foto aparece. A mesma {@link Foto} dá sempre a mesma
 * imagem. Aqui só há conta: quem lê os arquivos é o {@link Acervo}, e quem põe na tela é {@link Fotos}.
 */
public final class Revelar {
	public static final int LARG = 160, ALT = 120;
	/** Onde ficam os pés de quem posa sozinho. */
	private static final int MEIO = 80, CHAO = 110;
	/** Onde ficam os pés de quem voa, e o que sempre sobra por cima da crista dele. */
	private static final int NO_AR = 86, CEU = 5;
	/** O que sempre sobra de cada lado de quem posa, e de que largura para cima alguém é largo demais para ficar ao lado de outro. */
	private static final int LADO = 3, LARGO = 105;
	private static final int VULTO = 0x1E140C;

	/** Uma imagem na memória, em 0xAARRGGBB. */
	public record Imagem(int larg, int alt, int[] cor) {
		/** A mesma, só com o contorno: de quem ainda não se sabe a cara. */
		Imagem vulto() {
			return new Imagem(larg, alt, Arrays.stream(cor).map(c -> c & 0xFF000000 | VULTO).toArray());
		}
	}

	/** Onde está uma figura na folha dela, e onde são o meio e o pé, contados do canto da figura. */
	public record Corte(int x, int y, int larg, int alt, int meio, int pe) {}

	/** De onde vêm os desenhos de textures/gui/foto. */
	public interface Acervo {
		/** "fundo/edo_dia", "galeto/pirococo", "gente"... */
		Imagem imagem(String nome);

		/** @param grupo a espécie, "gente" ou "enfeites"; null se não existe */
		@Nullable Corte corte(String grupo, String nome);
	}

	/** Quanto de cada cor chega a quem está ali. */
	private record Luz(float r, float g, float b) {
		static final Luz CLARA = new Luz(1, 1, 1);

		static Luz de(Foto f) {
			final Luz l = switch (f.fundo()) {
				case Fundos.GRUTA -> new Luz(0.66f, 0.66f, 0.74f);
				case "brasa" -> new Luz(1.0f, 0.78f, 0.70f);
				case "fim" -> new Luz(0.88f, 0.82f, 0.96f);
				default -> switch (f.hora()) {
					case DIA -> CLARA;
					case AMANHECER, TARDE -> new Luz(1.06f, 0.88f, 0.76f);
					case NOITE -> f.cena().orElse(null) == Cena.LUZ ? new Luz(0.80f, 0.82f, 0.70f) : new Luz(0.62f, 0.68f, 0.90f);
				};
			};
			return f.clima() == Foto.Clima.CHUVA ? new Luz(l.r * 0.82f, l.g * 0.86f, l.b * 0.92f) : l;
		}
	}

	private final Foto foto;
	private final Acervo acervo;
	private final int[] p = new int[LARG * ALT];
	private final Luz luz;
	/** A claridade que sai de quem brilha, antes de se espalhar. */
	private final float[][] brilho = new float[3][LARG * ALT];

	private Revelar(Foto foto, Acervo acervo) {
		this.foto = foto;
		this.acervo = acervo;
		this.luz = Luz.de(foto);
	}

	/** A foto pronta: {@link #LARG} por {@link #ALT} pontos. */
	public static int[] foto(Foto f, Acervo acervo) {
		return new Revelar(f, acervo).revelar();
	}

	/** Só o galeto nesta pose, sem terra nenhuma atrás e com os pés no pé do quadro; todas as poses dele saem no mesmo tamanho. */
	public static int[] figura(String especie, Pose pose, int larg, int alt, Acervo acervo) {
		final int[] s = new int[larg * alt];
		final Corte c = acervo.corte(especie, pose.id());
		if (c == null)
			return s;
		float escala = 1;
		for (Pose p : Pose.DO_ESTUDIO) {
			final Corte d = acervo.corte(especie, p.id());
			if (d != null)
				escala = Math.min(escala, Math.min(larg / (float) d.larg, alt / (float) d.alt));
		}
		final Imagem t = acervo.imagem("galeto/" + especie);
		final int l = Math.clamp(Math.round(c.larg * escala), 1, larg), a = Math.clamp(Math.round(c.alt * escala), 1, alt), x0 = (larg - l) / 2, y0 = alt - a;
		for (int y = 0; y < a; y++)
			for (int x = 0; x < l; x++)
				s[(y0 + y) * larg + x0 + x] = ponto(t, c, x, y, escala);
		return s;
	}

	/** Uma terra com quem estiver nela: os {@code alt} pontos de baixo da foto. */
	public static int[] quadrinho(Quadrinho q, int alt, Acervo acervo) {
		final Revelar r = new Revelar(new Foto("", Pose.PARADO, q.fundo(), q.hora(), Foto.Clima.LIMPO, false, "", "", 0, Optional.empty(), ""), acervo);
		r.terra();
		for (Quadrinho.Quem x : q.quem())
			r.por(x);
		if (r.escuro())
			r.espalhar(5, 1.6f);
		r.beirada(0.14f);
		return Arrays.copyOfRange(r.p, (ALT - alt) * LARG, ALT * LARG);
	}

	private void por(Quadrinho.Quem q) {
		final Corte c = acervo.corte(q.grupo(), q.figura());
		if (c == null)
			return;
		// quem quase cabe fica do tamanho em que foi pintado: diminuir um tiquinho só borraria
		final float cabe = Math.min(q.larg() / (float) c.larg, q.alt() / (float) c.alt), escala = cabe > 0.9f ? 1 : cabe;
		final boolean gente = Quadrinho.gente(q);
		final Imagem folha = acervo.imagem(gente ? q.grupo() : "galeto/" + q.grupo());
		sombra(q.x(), q.pe(), c.larg * 0.40f * escala, 5 * escala, 0.52f);
		// o que conta é o meio da figura, e não onde ela pisa
		final int x = q.x() + Math.round(((q.virado() ? c.larg - c.meio : c.meio) - c.larg / 2f) * escala);
		figura(q.vulto() ? folha.vulto() : folha, gente || q.vulto() ? null : acervo.imagem("galeto/" + q.grupo() + "_luz"), c, x, q.pe(), escala, q.virado(), 0);
	}

	/** O mesmo desenho em outro tamanho, menor: cada ponto é a média dos que cabem nele. */
	public static int[] menor(int[] foto, int larg, int alt) {
		final int[] s = new int[larg * alt];
		for (int y = 0; y < alt; y++)
			for (int x = 0; x < larg; x++)
				s[y * larg + x] = media(foto, LARG, (float) x * LARG / larg, (float) y * ALT / alt, (float) (x + 1) * LARG / larg, (float) (y + 1) * ALT / alt, 0, 0, LARG, ALT);
		return s;
	}

	private int[] revelar() {
		terra();
		final Cena cena = foto.cena().orElse(null);
		final boolean escuro = escuro();
		if (cena == Cena.LUZ)
			clarear(0.55f);
		if (cena == Cena.SERENATA)
			cobrir("frente/lua");
		if (cena == Cena.REVOADA) { // os de trás vão ficando pequenos na fila
			final Corte c = acervo.corte(foto.especie(), "andando");
			galeto(foto.especie(), "andando", Math.max(20, c == null ? 0 : Math.round(c.meio * 0.32f) + 3), 95, 0.32f, false); // o rabo do último também cabe
			galeto(foto.especie(), "andando", 38, 98, 0.42f, false);
			galeto(foto.especie(), "andando", 62, 102, 0.56f, false);
			galeto(foto.especie(), foto.pose().id(), 108, 112, 1, false);
		} else if (cena == Cena.PAR && !foto.outro().isEmpty()) {
			danca(foto.outro(), 116, 108, true);
			danca(foto.especie(), 45, 112, false);
		} else if (cena == Cena.AMIZADE) {
			// quem abre as asas toma a foto toda: aí a pessoa fica na frente delas
			final Corte c = acervo.corte(foto.especie(), foto.pose().id());
			final boolean largo = c != null && c.larg > LARGO;
			if (!largo)
				pessoa(foto.outro(), 48, 107);
			galeto(foto.especie(), foto.pose().id(), 104, largo ? 108 : 113, 1, false);
			if (largo)
				pessoa(foto.outro(), 30, 113);
		} else if (cena == Cena.CARA) {
			galeto(foto.especie(), "cara", MEIO, ALT, 1, false);
			beirada(0.62f);
		} else if (cena == Cena.SONO) {
			cobrir("frente/poleiro");
			galeto(foto.especie(), "dormindo", MEIO, 95, 1, false);
		} else if (foto.pose() == Pose.VOANDO) {
			sombra(MEIO, CHAO + 1, 17, 3, 0.30f);
			final Corte c = acervo.corte(foto.especie(), "voando");
			galeto(foto.especie(), "voando", MEIO, c == null ? NO_AR : Math.max(NO_AR, c.pe + CEU), 1, false);
		} else
			galeto(foto.especie(), foto.pose().id(), cena == Cena.SERENATA ? 66 : MEIO, CHAO, 1, false);
		if (cena == Cena.BANHO && foto.clima() != Foto.Clima.CHUVA)
			lagoa();
		if (escuro || cena == Cena.LUZ)
			espalhar(cena == Cena.LUZ ? 12 : 5, cena == Cena.LUZ ? 15 : 1.6f);
		if (foto.clima() == Foto.Clima.CHUVA)
			cobrir("frente/chuva");
		if (foto.clima() == Foto.Clima.NEVE)
			cobrir("frente/neve");
		beirada(0.14f);
		return p;
	}

	private boolean escuro() {
		return foto.hora() == Foto.Hora.NOITE || foto.fundo().equals(Fundos.GRUTA) || foto.fundo().equals("fim");
	}

	// ---- o fundo ----

	private void terra() {
		final boolean semHora = foto.fundo().equals(Fundos.GRUTA) || foto.fundo().equals("brasa") || foto.fundo().equals("fim");
		final Imagem t = acervo.imagem("fundo/" + foto.fundo() + "_" + switch (semHora ? Foto.Hora.DIA : foto.hora()) {
			case DIA -> "dia";
			case NOITE -> "noite";
			default -> "tarde";
		});
		// de manhã o sol está do outro lado
		final boolean vira = foto.hora() == Foto.Hora.AMANHECER && !semHora;
		for (int y = 0; y < ALT; y++)
			for (int x = 0; x < LARG; x++) {
				int c = t.cor[y * LARG + (vira ? LARG - 1 - x : x)] | 0xFF000000;
				if (foto.clima() == Foto.Clima.CHUVA && !semHora) {
					final int cinza = (int) (0.3f * r(c) + 0.59f * g(c) + 0.11f * b(c));
					c = cor((r(c) * 0.55f + cinza * 0.45f) * 0.80f, (g(c) * 0.55f + cinza * 0.45f) * 0.84f, (b(c) * 0.55f + cinza * 0.45f) * 0.92f);
				} else if (foto.clima() == Foto.Clima.NEVE)
					c = mistura(c, 0xFFE0EAF2, 0.18f);
				p[y * LARG + x] = c;
			}
	}

	private void clarear(float quanto) {
		for (int i = 0; i < p.length; i++)
			p[i] = cor(r(p[i]) * quanto, g(p[i]) * quanto, b(p[i]) * quanto);
	}

	/** Um desenho do tamanho da foto por cima dela. */
	private void cobrir(String nome) {
		final Imagem t = acervo.imagem(nome);
		for (int i = 0; i < p.length; i++)
			p[i] = mistura(p[i], t.cor[i], (t.cor[i] >>> 24) / 255f);
	}

	/** Os cantos mais escuros, como em toda lente. */
	private void beirada(float quanto) {
		for (int y = 0; y < ALT; y++)
			for (int x = 0; x < LARG; x++) {
				final float d = (float) Math.hypot((x + 0.5) / LARG - 0.5, ((y + 0.5) / ALT - 0.5) * 0.9), k = 1 - quanto * macio((d - 0.34f) / 0.34f);
				final int i = y * LARG + x;
				p[i] = cor(r(p[i]) * k, g(p[i]) * k, b(p[i]) * k);
			}
	}

	private void sombra(int cx, int cy, float rx, float ry, float forca) {
		for (int y = Math.max(0, (int) (cy - ry)); y < Math.min(ALT, cy + ry + 1); y++)
			for (int x = Math.max(0, (int) (cx - rx)); x < Math.min(LARG, cx + rx + 1); x++) {
				final float d = (float) Math.hypot((x - cx) / rx, (y - cy) / ry), k = 1 - forca * macio((1 - d) / 0.45f);
				final int i = y * LARG + x;
				p[i] = cor(r(p[i]) * k, g(p[i]) * k, b(p[i]) * k);
			}
	}

	/** Água pelas canelas: a parte da frente cobre os pés. */
	private void lagoa() {
		for (int y = 98; y < ALT; y++)
			for (int x = 0; x < LARG; x++) {
				final float d = (float) Math.hypot((x - MEIO) / 66f, (y - 110) / 11f), anel = (float) Math.abs(Math.sin(d * 9));
				if (d < 1 && y > 103 + (Math.abs(x - MEIO) > 34 ? -6 : 0)) {
					final int i = y * LARG + x, agua = cor(74 * luz.r, 160 * luz.g, 190 * luz.b);
					p[i] = mistura(mistura(p[i], agua, 0.72f), cor(214 * luz.r, 240 * luz.g, 248 * luz.b), anel > 0.93f ? 0.6f : 0);
				}
			}
	}

	// ---- quem posa ----

	private void galeto(String especie, String pose, int onde, int y, float escala, boolean virado) {
		final Corte c = acervo.corte(especie, pose);
		if (c == null)
			return;
		final int antes = virado ? c.larg - c.meio : c.meio;
		// ninguém sai com o rabo para fora da foto
		final int x = escala < 1 || c.larg > LARG - 2 * LADO ? onde : Math.clamp(onde, LADO + antes, LARG - LADO - (c.larg - antes));
		final boolean noChao = !pose.equals("voando") && !pose.equals("cara") && !(pose.equals("dormindo") && foto.cena().orElse(null) == Cena.SONO);
		if (noChao) // quem dança já saiu do lugar em que o passo começou, e a sombra vai junto
			sombra(pose.equals("dancando") ? x - antes + c.larg / 2 : x, y, c.larg * 0.40f * escala, 5 * escala, 0.52f);
		figura(acervo.imagem("galeto/" + especie), acervo.imagem("galeto/" + especie + "_luz"), c, x, y, escala, virado, 0.24f * (1 - escala));
		if (escala < 1)
			return;
		final int alto = y - c.pe, lado = virado ? -1 : 1, direita = x + lado * (c.larg - c.meio);
		if (pose.equals("cantando")) {
			enfeite("nota", direita + lado * 5, alto + 14);
			enfeite("notas", direita + lado * 15, alto + 2);
		} else if (pose.equals("dormindo")) {
			enfeite("z", direita - lado * 4, alto - 1);
			enfeite("Z", direita + lado * 7, alto - 12);
		}
		if (pose.equals("trabalhando")) { // o que voa de onde ele bica
			enfeite("lascas", direita + lado * 5, y - 20);
			enfeite("lasca", direita + lado * 11, y - 31);
			enfeite("lasca", direita + lado * 14, y - 13);
			enfeite("lasca", direita - lado * 2, y - 33);
		}
		if (foto.dourada()) {
			final Random sorte = new Random(foto.hashCode() * 31L + x);
			for (int i = 0; i < 9; i++)
				enfeite(i % 3 == 0 ? "faisca" : "brilho", x - c.meio + sorte.nextInt(c.larg + 1), alto + 4 + sorte.nextInt(Math.max(1, c.alt - 6)));
		}
	}

	/** Quem dança anda de um lado para o outro: aqui o que conta é o meio da figura, e não o lugar em que o passo começou. */
	private void danca(String especie, int x, int y, boolean virado) {
		final Corte c = acervo.corte(especie, "dancando");
		if (c != null)
			galeto(especie, "dancando", x + (virado ? -1 : 1) * (c.meio - c.larg / 2), y, 1, virado);
	}

	private void pessoa(String corpo, int x, int y) {
		Corte c = acervo.corte("gente", corpo);
		if (c == null) // quem tem um corpo que não está na folha (um vendedor dos de sempre) aparece como alguém de lá
			c = acervo.corte("gente", "morador_" + Math.floorMod(corpo.hashCode(), 18));
		if (c == null)
			return;
		sombra(x, y, c.larg * 0.42f, 5, 0.52f);
		figura(acervo.imagem("gente"), null, c, x, y, 1, false, 0);
	}

	/** Uma coisinha solta, com o meio neste ponto; ela não muda com a luz. */
	private void enfeite(String nome, int cx, int cy) {
		final Corte c = acervo.corte("enfeites", nome);
		final Imagem t = acervo.imagem("enfeites");
		final int x0 = Math.clamp(cx - c.larg / 2, 1, LARG - 1 - c.larg), y0 = Math.clamp(cy - c.alt / 2, 1, ALT - 1 - c.alt);
		for (int y = 0; y < c.alt; y++)
			for (int x = 0; x < c.larg; x++) {
				final int cor = t.cor[(c.y + y) * t.larg + c.x + x];
				if (cor >>> 24 > 127)
					p[(y0 + y) * LARG + x0 + x] = cor | 0xFF000000;
			}
	}

	/** @param nevoa quem está longe some um pouco na claridade do fundo */
	private void figura(Imagem folha, @Nullable Imagem acesa, Corte c, int x, int y, float escala, boolean virado, float nevoa) {
		final int larg = Math.round(c.larg * escala), alt = Math.round(c.alt * escala), x0 = x - Math.round((virado ? c.larg - c.meio : c.meio) * escala), y0 = y - Math.round(c.pe * escala);
		for (int dy = Math.max(0, -y0); dy < alt && y0 + dy < ALT; dy++)
			for (int dx = Math.max(0, -x0); dx < larg && x0 + dx < LARG; dx++) {
				final int fx = virado ? larg - 1 - dx : dx;
				final int cor = ponto(folha, c, fx, dy, escala);
				if (cor >>> 24 < 128)
					continue;
				final int i = (y0 + dy) * LARG + x0 + dx;
				int sai = cor(r(cor) * luz.r, g(cor) * luz.g, b(cor) * luz.b);
				if (nevoa > 0)
					sai = mistura(sai, p[i], nevoa);
				final int fogo = acesa == null ? 0 : ponto(acesa, c, fx, dy, escala);
				if (fogo >>> 24 > 24) {
					final float k = (fogo >>> 24) / 255f;
					sai = mistura(sai, cor | 0xFF000000, k);
					brilho[0][i] = r(fogo) * k;
					brilho[1][i] = g(fogo) * k;
					brilho[2][i] = b(fogo) * k;
				}
				p[i] = sai;
			}
	}

	private static int ponto(Imagem t, Corte c, int x, int y, float escala) {
		if (escala == 1)
			return t.cor[(c.y + y) * t.larg + c.x + x];
		return media(t.cor, t.larg, c.x + x / escala, c.y + y / escala, c.x + (x + 1) / escala, c.y + (y + 1) / escala, c.x, c.y, c.x + c.larg, c.y + c.alt);
	}

	/** A claridade de quem acende se espalha em volta: três médias seguidas fazem um halo redondo. */
	private void espalhar(int raio, float forca) {
		for (int k = 0; k < 3; k++) {
			float[] a = brilho[k];
			for (int volta = 0; volta < 3; volta++)
				a = borrar(borrar(a, raio, LARG, ALT, 1, LARG), raio, ALT, LARG, LARG, 1);
			brilho[k] = a;
		}
		for (int i = 0; i < p.length; i++)
			p[i] = cor(r(p[i]) + brilho[0][i] * forca, g(p[i]) + brilho[1][i] * forca, b(p[i]) + brilho[2][i] * forca);
	}

	private static float[] borrar(float[] a, int raio, int n, int linhas, int passo, int entre) {
		final float[] s = new float[a.length];
		for (int l = 0; l < linhas; l++) {
			float soma = 0;
			for (int i = -raio; i < n; i++) {
				if (i + raio < n)
					soma += a[l * entre + (i + raio) * passo];
				if (i - raio - 1 >= 0)
					soma -= a[l * entre + (i - raio - 1) * passo];
				if (i >= 0)
					s[l * entre + i * passo] = soma / (2 * raio + 1);
			}
		}
		return s;
	}

	// ---- contas de cor ----

	/** A cor média de um pedaço da imagem, do canto (x0, y0) ao (x1, y1), sem sair do recorte. O vazio não escurece a média: só diminui o cheio. */
	private static int media(int[] a, int larg, float x0, float y0, float x1, float y1, int deX, int deY, int ateX, int ateY) {
		float r = 0, g = 0, b = 0, cheio = 0, tudo = 0;
		for (int y = Math.max(deY, (int) y0); y < Math.min(ateY, Math.ceil(y1)); y++)
			for (int x = Math.max(deX, (int) x0); x < Math.min(ateX, Math.ceil(x1)); x++) {
				final float peso = (Math.min(x + 1, x1) - Math.max(x, x0)) * (Math.min(y + 1, y1) - Math.max(y, y0));
				final int c = a[y * larg + x];
				final float q = peso * (c >>> 24) / 255f;
				r += r(c) * q;
				g += g(c) * q;
				b += b(c) * q;
				cheio += q;
				tudo += peso;
			}
		return cheio <= 0 ? 0 : Math.round(255 * cheio / tudo) << 24 | cor(r / cheio, g / cheio, b / cheio) & 0xFFFFFF;
	}

	private static int r(int c) {
		return c >> 16 & 255;
	}

	private static int g(int c) {
		return c >> 8 & 255;
	}

	private static int b(int c) {
		return c & 255;
	}

	private static int cor(float r, float g, float b) {
		return 0xFF000000 | Math.clamp(Math.round(r), 0, 255) << 16 | Math.clamp(Math.round(g), 0, 255) << 8 | Math.clamp(Math.round(b), 0, 255);
	}

	private static int mistura(int a, int b, float k) {
		return cor(r(a) + (r(b) - r(a)) * k, g(a) + (g(b) - g(a)) * k, b(a) + (b(b) - b(a)) * k);
	}

	private static float macio(float t) {
		final float v = Math.clamp(t, 0f, 1f);
		return v * v * (3 - 2 * v);
	}

	/** Um vazio do tamanho da foto, para quando faltar um desenho. */
	static int[] vazia() {
		final int[] a = new int[LARG * ALT];
		Arrays.fill(a, 0xFF6B4A2E);
		return a;
	}
}
