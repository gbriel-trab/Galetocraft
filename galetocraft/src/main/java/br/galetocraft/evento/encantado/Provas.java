package br.galetocraft.evento.encantado;

import br.galetocraft.casa.PoleiroVida;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.efeito.Miudos;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.evento.encantado.Cenario.Coisa;
import br.galetocraft.evento.encantado.Quadro.Que;
import br.galetocraft.galo.Individuo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * As tarefas dos eventos, uma para cada Encantado e cada uma com a cara dele: o ninho da fênix pede gravetos, o general de olhos cobertos
 * só deixa chegar quem não faz barulho... Todas cabem numa frase, duram menos de um minuto e se fazem andando, pulando ou agachando.
 * Errar não machuca nem acaba com nada: é só tentar outra vez.
 */
final class Provas {
	private Provas() {}

	static Prova de(String nome) {
		return switch (nome) {
			case "ninho" -> new Ninho();
			case "conchas" -> new Conchas();
			case "cogumelos" -> new Cogumelos();
			case "monte" -> new Monte();
			case "argolas" -> new Argolas();
			case "hastes" -> new Hastes();
			case "chamas" -> new Chamas();
			case "musica" -> new Musica();
			case "eclipse" -> new Eclipse();
			case "luz" -> new Luz();
			case "corvos" -> new Corvos();
			case "passos" -> new Passos();
			case "velas" -> new Velas();
			case "naufragio" -> new Naufragio();
			default -> throw new IllegalArgumentException("tarefa que não existe: " + nome);
		};
	}

	abstract static class Prova {
		Cenario c;

		/** Põe as coisas no lugar. */
		abstract void montar();

		/** Alguém chegou ao meio: daqui em diante vale. */
		void comecar() {}

		void tick(List<ServerPlayer> ali) {}

		/** A que distância uma pessoa encosta nesta coisa (0 = não se encosta nela). */
		double alcance(Coisa x) {
			return 0;
		}

		void tocou(ServerPlayer p, Coisa x) {}

		/** Esta coisa continua no cenário enquanto ele vem chegando. */
		boolean fica(Coisa x) {
			return false;
		}

		void sair() {}

		List<GaloEntity> copias() {
			return List.of();
		}
	}

	private static void joga(ServerPlayer p, Vec3 forca) {
		p.setDeltaMovement(forca);
		p.hurtMarked = true;
		p.resetFallDistance();
	}

	// ---------------------------------------------------------------- Pirococó: o ninho em brasa

	/** Encoste nos gravetos, e eles vão atrás de você; chegue ao ninho, e eles vão para o fogo. */
	private static final class Ninho extends Prova {
		private Coisa ninho;

		@Override
		void montar() {
			ninho = c.por(Que.NINHO, c.meio);
			final double comeca = c.mundo.getRandom().nextDouble() * 6;
			for (int i = 0; i < c.evento.passos(); i++)
				c.por(Que.GRAVETO, c.naRoda(comeca + i * Math.PI * 2 / c.evento.passos(), 7 + i % 2 * 3)).giro = i * 77;
		}

		@Override
		double alcance(Coisa x) {
			return x.que == Que.GRAVETO && x.quem < 0 ? 1.5 : 0;
		}

		@Override
		void tocou(ServerPlayer p, Coisa x) {
			x.quem = p.getId();
			c.mudou();
			c.som(x.onde, SoundEvents.ITEM_PICKUP, 0.7f, 0.8f);
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			for (Coisa x : c.todas(Que.GRAVETO)) {
				if (x.quem < 0)
					continue;
				final ServerPlayer p = ali.stream().filter(q -> q.getId() == x.quem).findFirst().orElse(null);
				if (p == null) { // foi embora: ele fica no chão onde estava
					x.quem = -1;
					c.mudou();
				} else if (p.position().subtract(c.meio).horizontalDistance() < 2.8) {
					c.tirar(x);
					c.fez(c.meio);
					ninho.estado = c.feitos();
					c.som(c.meio, SoundEvents.FIRECHARGE_USE, 0.8f, 0.8f + 0.1f * c.feitos());
				} else if (c.noChao(p.getX(), p.getZ()) instanceof Vec3 v)
					x.onde = v;
			}
		}

		@Override
		boolean fica(Coisa x) {
			return x == ninho;
		}
	}

	// ---------------------------------------------------------------- Cocórrego: as conchas da maré

	/** Cada onda traz conchas e a seguinte as leva: pegue antes. */
	private static final class Conchas extends Prova {
		private static final int ONDA = 64, FICAM = 150, JUNTAS = 5;

		@Override
		void montar() {
			for (int i = 0; i < 3; i++)
				concha(false);
		}

		private void concha(boolean leva) {
			final Coisa x = c.por(Que.CONCHA, c.algum(3, Cenario.RAIO, 4, c.todas(Que.CONCHA).stream().map(k -> k.onde).toList()));
			x.giro = c.mundo.getRandom().nextFloat() * 360;
			x.ate = leva ? c.agora() + FICAM : 0;
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			if (c.agora() % ONDA != 0)
				return;
			c.som(c.meio, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.9f, 0.7f);
			for (int i = 0; i < 2 && c.todas(Que.CONCHA).size() < JUNTAS; i++)
				concha(true);
		}

		@Override
		double alcance(Coisa x) {
			return 1.5;
		}

		@Override
		void tocou(ServerPlayer p, Coisa x) {
			c.tirar(x);
			c.fez(x.onde);
			c.som(x.onde, SoundEvents.BUBBLE_POP, 1, 1.2f);
		}
	}

	// ---------------------------------------------------------------- Esporocó: o jardim que estoura

	/** Pule nos cogumelos: cada um joga a pessoa para cima e se desfaz em esporos. */
	private static final class Cogumelos extends Prova {
		@Override
		void montar() {
			for (int i = 0; i < c.evento.passos(); i++)
				c.por(Que.COGUMELO, c.naRoda(i * Math.PI * 2 / c.evento.passos(), 4.5 + i % 2 * 4)).giro = i * 60;
		}

		@Override
		double alcance(Coisa x) {
			return x.estado == 0 ? 1.35 : 0;
		}

		@Override
		void tocou(ServerPlayer p, Coisa x) {
			x.estado = 1;
			x.ate = c.agora() + 14;
			joga(p, new Vec3(p.getDeltaMovement().x, 0.78, p.getDeltaMovement().z));
			p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 25, 0, true, false, false));
			c.fez(x.onde);
			c.som(x.onde, SoundEvents.SLIME_JUMP, 1, 0.8f);
			c.som(x.onde, SoundEvents.PUFFER_FISH_BLOW_OUT, 0.8f, 0.7f);
		}
	}

	// ---------------------------------------------------------------- Cocorak: o que anda por baixo da areia

	/** A corcova corre por baixo da areia, para, e corre de novo: chegue em cima dela. */
	private static final class Monte extends Prova {
		private static final double ANDA = 0.3;
		private static final int PARA = 50, FUNDO = 16;
		private Coisa monte;
		private Vec3 vai;
		private int parado, some;

		@Override
		void montar() {
			monte = c.por(Que.MONTE, c.meio);
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			if (some > 0) {
				if (--some == 0) {
					monte.onde = c.algum(6, Cenario.RAIO, 9, ali.stream().map(ServerPlayer::position).toList());
					monte.estado = 0;
					parado = 0;
					vai = null;
					c.mudou();
					c.som(monte.onde, SoundEvents.SAND_BREAK, 1.2f, 0.6f);
				}
				return;
			}
			if (vai == null) {
				if (++parado < PARA)
					return;
				vai = c.algum(4, Cenario.RAIO, 7, ali.stream().map(ServerPlayer::position).toList());
				monte.estado = 1;
				c.som(monte.onde, SoundEvents.WARDEN_DIG, 0.5f, 1.4f);
			}
			final Vec3 falta = vai.subtract(monte.onde);
			if (falta.horizontalDistance() < ANDA) {
				vai = null;
				parado = 0;
				monte.estado = 0;
			} else {
				final Vec3 passo = monte.onde.add(new Vec3(falta.x, 0, falta.z).normalize().scale(ANDA)), chao = c.noChao(passo.x, passo.z);
				monte.onde = chao == null ? new Vec3(passo.x, monte.onde.y, passo.z) : chao;
				monte.giro = (float) Math.toDegrees(Math.atan2(falta.z, falta.x));
				if (c.agora() % 5 == 0)
					c.som(monte.onde, SoundEvents.SAND_STEP, 0.9f, 0.6f);
			}
			if (c.agora() % 2 == 0)
				c.mudou();
		}

		@Override
		double alcance(Coisa x) {
			return some > 0 ? 0 : 1.7;
		}

		@Override
		void tocou(ServerPlayer p, Coisa x) {
			if (some > 0)
				return;
			some = FUNDO;
			x.estado = 2;
			c.fez(x.onde);
			c.som(x.onde, SoundEvents.SAND_BREAK, 1.4f, 0.8f);
			joga(p, new Vec3(0, 0.42, 0));
		}
	}

	// ---------------------------------------------------------------- Cocórion: as argolas de vento

	/** Passe por dentro da argola acesa: o vento joga a pessoa na direção da seguinte. */
	private static final class Argolas extends Prova {
		private final List<Coisa> ordem = new ArrayList<>();

		@Override
		void montar() {
			final int n = c.evento.passos();
			for (int i = 0; i < n; i++)
				ordem.add(c.por(Que.ARGOLA, c.naRoda(i * 2 * Math.PI * 2 / n, 8.5))); // de duas em duas: cada voo cruza o meio
			for (int i = 0; i < n; i++) {
				final Vec3 de = ordem.get(i).onde, para = i + 1 < n ? ordem.get(i + 1).onde : c.meio;
				ordem.get(i).giro = (float) Math.toDegrees(Math.atan2(para.x - de.x, para.z - de.z));
			}
			ordem.getFirst().estado = 1;
		}

		@Override
		double alcance(Coisa x) {
			return x.estado == 1 ? 1.5 : 0;
		}

		@Override
		void tocou(ServerPlayer p, Coisa x) {
			ordem.remove(x);
			c.tirar(x);
			c.fez(x.onde);
			final Vec3 la = ordem.isEmpty() ? c.meio : ordem.getFirst().onde, falta = la.subtract(p.position());
			if (!ordem.isEmpty())
				ordem.getFirst().estado = 1;
			// no ar, o jogo segura um décimo da velocidade a cada tick: assim ele cai um pouco antes da próxima
			final double longe = falta.horizontalDistance(), forca = Math.min(1.35, Math.max(0, longe - 3) / 11.5);
			joga(p, longe < 0.1 ? new Vec3(0, 0.7, 0) : new Vec3(falta.x / longe * forca, 0.7, falta.z / longe * forca));
			p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 34, 0, true, false, false));
			c.som(x.onde, SoundEvents.WIND_CHARGE_BURST, 1, 1.1f);
		}
	}

	// ---------------------------------------------------------------- Cocórvolt: as hastes da tempestade

	/** Encoste nas quatro hastes: cada uma segura a carga por uns segundos, e as quatro têm de estar acesas ao mesmo tempo. */
	private static final class Hastes extends Prova {
		private static final int SEGURA = 240;
		private final Map<Coisa, Integer> acesas = new HashMap<>();

		@Override
		void montar() {
			for (int i = 0; i < c.evento.passos(); i++)
				c.por(Que.HASTE, c.naRoda(0.4 + i * Math.PI * 2 / c.evento.passos(), 8));
		}

		@Override
		double alcance(Coisa x) {
			return x.estado == 0 ? 1.6 : 0;
		}

		@Override
		void tocou(ServerPlayer p, Coisa x) {
			x.estado = 1;
			acesas.put(x, c.agora() + SEGURA);
			c.fez(x.onde);
			c.som(x.onde, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7f, 1.4f);
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			if (c.feitos() < c.evento.passos() && acesas.entrySet().removeIf(e -> {
				if (e.getValue() > c.agora())
					return false;
				e.getKey().estado = 0;
				c.som(e.getKey().onde, SoundEvents.COPPER_BULB_TURN_OFF, 1, 0.8f);
				return true;
			}))
				c.refaz(acesas.size());
		}

		@Override
		boolean fica(Coisa x) {
			return true;
		}
	}

	// ---------------------------------------------------------------- Renacocó: as três chamas

	/** As três chamas acendem numa ordem; encoste nelas na mesma ordem. Primeiro três, depois quatro. */
	private static final class Chamas extends Prova {
		private static final int ACENDE = 13, APAGA = 7, RESPIRA = 26;
		private final List<Coisa> tres = new ArrayList<>();
		private final List<Integer> ordem = new ArrayList<>();
		private int comecaEm, mostrada, espera = RESPIRA, certas;
		private boolean mostrando;

		@Override
		void montar() {
			for (int i = 0; i < 3; i++) {
				final Coisa x = c.por(Que.BRASEIRO, c.naRoda(Math.PI / 2 + i * Math.PI * 2 / 3, 5));
				x.giro = i; // a cor
				tres.add(x);
			}
		}

		@Override
		void comecar() {
			sortear(3);
		}

		private void sortear(int quantas) {
			comecaEm = c.feitos();
			ordem.clear();
			for (int i = 0; i < quantas; i++) {
				int q = c.mundo.getRandom().nextInt(3);
				if (i > 0 && q == ordem.getLast())
					q = (q + 1 + c.mundo.getRandom().nextInt(2)) % 3;
				ordem.add(q);
			}
			mostrar();
		}

		private void mostrar() {
			mostrando = true;
			mostrada = 0;
			certas = 0;
			espera = RESPIRA;
			tres.forEach(x -> x.estado = 0);
			c.mudou();
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			if (!mostrando || --espera > 0)
				return;
			final boolean acesa = tres.stream().anyMatch(x -> x.estado == 1);
			tres.forEach(x -> x.estado = 0);
			c.mudou();
			if (acesa) {
				espera = APAGA;
				mostrando = mostrada < ordem.size();
				return;
			}
			acende(ordem.get(mostrada++));
			espera = ACENDE;
		}

		private void acende(int qual) {
			final Coisa x = tres.get(qual);
			x.estado = 1;
			c.mudou();
			c.som(x.onde, SoundEvents.NOTE_BLOCK_CHIME, 1.3f, new float[] { 0.79f, 1, 1.26f }[qual]);
			c.som(x.onde, SoundEvents.FIRECHARGE_USE, 0.4f, 1.3f);
		}

		@Override
		double alcance(Coisa x) {
			// a que acabou de acertar continua acesa, e quem ainda está nela não erra
			return mostrando || x.estado == 1 ? 0 : 1.5;
		}

		@Override
		void tocou(ServerPlayer p, Coisa x) {
			if (mostrando || certas >= ordem.size())
				return;
			final int qual = tres.indexOf(x);
			tres.forEach(y -> y.estado = 0);
			if (ordem.get(certas) != qual) {
				c.som(x.onde, SoundEvents.FIRE_EXTINGUISH, 0.9f, 0.9f);
				c.refaz(comecaEm);
				mostrar();
				return;
			}
			certas++;
			acende(qual);
			c.fez(x.onde);
			if (certas == ordem.size() && c.feitos() < c.evento.passos())
				sortear(c.evento.passos() - c.feitos());
		}

		@Override
		boolean fica(Coisa x) {
			x.estado = 1;
			return true;
		}
	}

	// ---------------------------------------------------------------- Sirenocó: a música da maré

	/** Siga a música: cada nota leva à seguinte, e todas juntas são a melodia dela. */
	private static final class Musica extends Prova {
		private static final float[] TONS = { 0.75f, 1.19f, 1.12f, 1, 0.89f, 1.5f, 1.33f, 1.5f };
		private double angulo;

		@Override
		void montar() {
			angulo = c.mundo.getRandom().nextDouble() * Math.PI * 2;
			nota();
		}

		private void nota() {
			angulo += 1.15 + c.mundo.getRandom().nextDouble() * 0.5;
			c.por(Que.NOTA, c.naRoda(angulo, 6 + c.mundo.getRandom().nextInt(6))).estado = c.feitos();
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			if (c.agora() % 16 == 0)
				c.todas(Que.NOTA).forEach(x -> c.som(x.onde, SoundEvents.NOTE_BLOCK_FLUTE, 1.4f, TONS[x.estado % TONS.length]));
		}

		@Override
		double alcance(Coisa x) {
			return 1.6;
		}

		@Override
		void tocou(ServerPlayer p, Coisa x) {
			c.tirar(x);
			c.fez(x.onde);
			c.som(x.onde, SoundEvents.NOTE_BLOCK_HARP, 1.2f, TONS[x.estado % TONS.length]);
			if (c.feitos() < c.evento.passos())
				nota();
		}
	}

	// ---------------------------------------------------------------- Alvorante: o eclipse

	/** O Sol e a Lua dão voltas por cima da roda, um contra o outro: pule quando eles se juntarem. */
	private static final class Eclipse extends Prova {
		private static final double ALTO = 5.2, LONGE = 4, VOLTA = Math.PI / 76, JUNTOS = 2.7, RODA = 5.5;
		private final Map<UUID, Boolean> noChao = new HashMap<>();
		private Coisa sol, lua;
		private int cego;

		@Override
		void montar() {
			final Coisa roda = c.por(Que.RODA, c.meio);
			roda.giro = (float) RODA;
			sol = c.por(Que.SOL, c.meio);
			lua = c.por(Que.LUA, c.meio);
			girar();
		}

		private void girar() {
			final double a = c.agora() * VOLTA + Math.PI / 4;
			sol.onde = c.meio.add(Math.cos(a) * LONGE, ALTO, Math.sin(a) * LONGE);
			lua.onde = c.meio.add(Math.cos(-a) * LONGE, ALTO, Math.sin(-a) * LONGE);
		}

		private boolean juntos() {
			return sol.onde.distanceTo(lua.onde) < JUNTOS;
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			final boolean antes = juntos();
			girar();
			if (c.agora() % 2 == 0)
				c.mudou();
			if (juntos() && !antes)
				c.som(sol.onde, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.8f);
			if (cego > 0)
				cego--;
			for (ServerPlayer p : ali) {
				final boolean era = Boolean.TRUE.equals(noChao.put(p.getUUID(), p.onGround()));
				if (!era || p.onGround() || p.getKnownMovement().y <= 0.05 || p.position().subtract(c.meio).horizontalDistance() > RODA)
					continue;
				if (juntos() && cego == 0) {
					cego = 24; // um pulo por encontro
					sol.estado++;
					c.fez(c.meio);
					c.som(c.meio, SoundEvents.TRIDENT_THUNDER, 0.3f, 1.8f);
				} else if (cego == 0)
					c.som(p.position(), SoundEvents.NOTE_BLOCK_BASS, 0.6f, 0.7f);
			}
		}

		@Override
		boolean fica(Coisa x) {
			return x.que != Que.RODA;
		}
	}

	// ---------------------------------------------------------------- Cisnevão: a luz da aurora

	/** Uma luz da aurora passeia pela neve: ande junto com ela. */
	private static final class Luz extends Prova {
		private static final double ANDA = 0.115, LARGA = 2.7;
		private Coisa luz;
		private Vec3 vai;
		private int dentro;

		@Override
		void montar() {
			luz = c.por(Que.LUZ, c.meio);
			luz.giro = (float) LARGA;
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			if (vai == null || vai.subtract(luz.onde).horizontalDistance() < 0.4)
				vai = c.algum(3, Cenario.RAIO - 1, 6, List.of(luz.onde));
			final Vec3 falta = vai.subtract(luz.onde), passo = luz.onde.add(new Vec3(falta.x, 0, falta.z).normalize().scale(ANDA)), chao = c.noChao(passo.x, passo.z);
			luz.onde = new Vec3(passo.x, chao == null ? luz.onde.y : luz.onde.y + Math.clamp(chao.y - luz.onde.y, -0.25, 0.25), passo.z);
			final boolean com = ali.stream().anyMatch(p -> p.position().subtract(luz.onde).horizontalDistance() < LARGA);
			luz.estado = com ? 1 : 0;
			if (com && ++dentro % 20 == 0)
				c.fez(luz.onde);
			if (c.agora() % 2 == 0)
				c.mudou();
		}

		@Override
		boolean fica(Coisa x) {
			return true;
		}
	}

	// ---------------------------------------------------------------- Corvéu: qual é o verdadeiro

	/** Cinco Corvéus em roda, e só um vira a cabeça para olhar para você: encoste nele. Os outros são só penas. */
	private static final class Corvos extends Prova {
		private static final int QUANTOS = 5;
		private final List<GaloEntity> todos = new ArrayList<>();
		private int certo, espera;

		@Override
		void montar() {
			roda();
		}

		private void roda() {
			certo = c.mundo.getRandom().nextInt(QUANTOS);
			final double comeca = c.mundo.getRandom().nextDouble() * 6;
			for (int i = 0; i < QUANTOS; i++) {
				final double a = comeca + i * Math.PI * 2 / QUANTOS;
				final Vec3 v = c.naRoda(a, 6.5);
				final GaloEntity g = copia(c, v, (float) Math.toDegrees(a) + 180 - 90 + 55 * (i % 2 * 2 - 1));
				if (g != null)
					todos.add(g);
				else if (certo >= todos.size())
					certo = 0;
			}
			espera = 0;
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			if (espera > 0 && --espera == 0)
				roda();
			if (c.agora() % 40 == 1) // pretos, e no escuro: quem está aqui enxerga
				ali.forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false)));
			if (espera > 0)
				return;
			for (int i = 0; i < todos.size(); i++) {
				final GaloEntity g = todos.get(i);
				if (g.isRemoved())
					continue;
				final ServerPlayer p = ali.stream().min(java.util.Comparator.comparingDouble(q -> q.distanceToSqr(g))).orElse(null);
				if (i == certo && p != null)
					vira(g, (float) Math.toDegrees(Math.atan2(p.getZ() - g.getZ(), p.getX() - g.getX())) - 90);
				if (p == null || p.position().subtract(g.position()).horizontalDistance() > 1.8)
					continue;
				if (i != certo) {
					desfaz(g);
					c.som(g.position(), SoundEvents.PARROT_IMITATE_WITCH, 0.8f, 0.8f);
					continue;
				}
				c.fez(g.position());
				todos.forEach(Provas::desfaz);
				todos.clear();
				espera = 24;
				return;
			}
		}

		@Override
		void sair() {
			todos.forEach(Provas::desfaz);
			todos.clear();
		}

		@Override
		List<GaloEntity> copias() {
			return todos;
		}

		/** Para a prova: qual é o verdadeiro. */
		GaloEntity certo() {
			return espera > 0 || todos.isEmpty() ? null : todos.get(certo);
		}
	}

	private static GaloEntity copia(Cenario c, Vec3 onde, float giro) {
		final var e = DadosGaletocraft.get().especie(c.evento.especie());
		final GaloEntity g = GaloEntity.porCopia(c.mundo, e.id(), Individuo.novo(e, c.mundo.getRandom(), 50), Papel.COMPANHIA, onde, giro);
		if (g != null) {
			g.setNoAi(true);
			fumaca(c, onde);
		}
		return g;
	}

	private static void vira(GaloEntity g, float giro) {
		final float novo = net.minecraft.util.Mth.approachDegrees(g.getYRot(), giro, 9);
		g.setYRot(novo);
		g.setYBodyRot(novo);
		g.setYHeadRot(novo);
	}

	private static void fumaca(Cenario c, Vec3 onde) {
		c.mundo.sendParticles(Miudos.NUVEM, onde.x, onde.y + 0.7, onde.z, 12, 0.35, 0.5, 0.35, 0.04);
	}

	private static void desfaz(GaloEntity g) {
		if (g.isRemoved() || !(g.level() instanceof ServerLevel mundo))
			return;
		PoleiroVida.penas(mundo, g, 14);
		g.discard();
	}

	// ---------------------------------------------------------------- Alectarion: o general de olhos cobertos

	/** Ele não vê, mas ouve tudo: chegue até ele agachado. Quem anda de pé dentro da roda leva um empurrão. */
	private static final class Passos extends Prova {
		private static final double OUVE = 9;
		private final Map<UUID, Vec3> antes = new HashMap<>();
		private final Map<UUID, Integer> quieto = new HashMap<>();
		private Coisa roda;
		private GaloEntity general;
		private int troca;

		@Override
		void montar() {
			roda = c.por(Que.RODA, c.meio);
			roda.giro = (float) OUVE;
			general = copia(c, c.meio, c.mundo.getRandom().nextFloat() * 360);
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			if (troca > 0) {
				if (--troca == 0) {
					final Vec3 v = c.algum(3, 7, 7, ali.stream().map(ServerPlayer::position).toList());
					general = copia(c, v, c.mundo.getRandom().nextFloat() * 360);
					roda.onde = v;
					c.mudou();
				}
				return;
			}
			if (general == null || general.isRemoved())
				return;
			for (ServerPlayer p : ali) {
				final Vec3 aqui = p.position(), era = antes.put(p.getUUID(), aqui), dele = aqui.subtract(general.position());
				final double longe = dele.horizontalDistance();
				if (quieto.merge(p.getUUID(), -1, Integer::sum) > 0 || era == null || longe > OUVE)
					continue;
				final double andou = aqui.subtract(era).horizontalDistance();
				if (!p.isShiftKeyDown() && andou > 0.05 && andou < 1.5) {
					quieto.put(p.getUUID(), 24);
					roda.estado++;
					c.mudou();
					general.setYRot((float) Math.toDegrees(Math.atan2(dele.z, dele.x)) - 90);
					general.setYBodyRot(general.getYRot());
					general.setYHeadRot(general.getYRot());
					general.tocar(GaloEntity.EXIBIR);
					joga(p, new Vec3(dele.x / Math.max(0.1, longe) * 1.1, 0.42, dele.z / Math.max(0.1, longe) * 1.1));
					c.som(general.position(), SoundEvents.MACE_SMASH_GROUND, 0.7f, 0.9f);
				} else if (longe < 2.3) {
					c.fez(general.position());
					desfaz(general);
					troca = 20;
					return;
				}
			}
		}

		@Override
		void sair() {
			if (general != null)
				desfaz(general);
		}

		@Override
		List<GaloEntity> copias() {
			return general == null || general.isRemoved() ? List.of() : List.of(general);
		}
	}

	// ---------------------------------------------------------------- Vésperon: as velas da véspera

	/** O escuro vai apagando as velas, uma por uma: encoste nas apagadas para acender de novo. */
	private static final class Velas extends Prova {
		private static final int QUANTAS = 6, APAGA = 26;
		private final Set<Coisa> todas = new HashSet<>();

		@Override
		void montar() {
			for (int i = 0; i < QUANTAS; i++)
				todas.add(c.por(Que.VELA, c.naRoda(i * Math.PI * 2 / QUANTAS, 5.5)));
		}

		@Override
		void tick(List<ServerPlayer> ali) {
			if (c.agora() % APAGA != 0)
				return;
			final List<Coisa> acesas = c.todas(Que.VELA).stream().filter(x -> x.estado == 0).toList();
			if (acesas.isEmpty())
				return;
			final Coisa x = acesas.get(c.mundo.getRandom().nextInt(acesas.size()));
			x.estado = 1;
			c.mudou();
			c.som(x.onde, SoundEvents.CANDLE_EXTINGUISH, 1.2f, 0.7f);
		}

		@Override
		double alcance(Coisa x) {
			return x.estado == 1 ? 1.5 : 0;
		}

		@Override
		void tocou(ServerPlayer p, Coisa x) {
			x.estado = 0;
			c.fez(x.onde);
			c.som(x.onde, SoundEvents.FLINTANDSTEEL_USE, 0.8f, 1.2f);
		}

		@Override
		boolean fica(Coisa x) {
			x.estado = 1; // antes de ele chegar, todas se apagam
			return true;
		}
	}

	// ---------------------------------------------------------------- Abissário: o navio naufragado

	/** A bússola do capitão aponta para a lanterna perdida mais perto. Quem chega nela a acende, e ela volta voando para o navio. */
	private static final class Naufragio extends Prova {
		private Coisa navio;

		@Override
		void montar() {
			navio = c.por(Que.NAVIO, c.meio);
			navio.giro = c.mundo.getRandom().nextFloat() * 360;
			for (int i = 0; i < c.evento.passos(); i++)
				c.por(Que.LANTERNA, c.algum(6.5, Cenario.RAIO, 6, c.todas(Que.LANTERNA).stream().map(k -> k.onde).toList())).giro = c.mundo.getRandom().nextFloat() * 360;
		}

		@Override
		double alcance(Coisa x) {
			return x.que == Que.LANTERNA && x.estado == 0 ? 1.8 : 0;
		}

		@Override
		void tocou(ServerPlayer p, Coisa x) {
			c.fez(x.onde);
			x.estado = navio.estado = c.feitos(); // o número diz em que gancho do navio ela vai ficar
			c.som(x.onde, SoundEvents.FLINTANDSTEEL_USE, 0.8f, 0.9f);
			c.som(c.meio, SoundEvents.BELL_BLOCK, 0.9f, 0.55f + 0.05f * x.estado);
		}

		@Override
		boolean fica(Coisa x) {
			return true;
		}
	}

	/** Para as provas: o Corvéu de verdade. */
	static GaloEntity testeCerto(Prova p) {
		return p instanceof Corvos x ? x.certo() : null;
	}
}
