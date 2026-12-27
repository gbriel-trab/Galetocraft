package br.galetocraft.teste.cena;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.AcessoPoleiro;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.registro.ModEntidades;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.Vec3;

/** O arrasta-pé dos moradores: pares, compasso, quem sobra, quem chega depois, e tudo o que acaba com a dança. E as 24 espécies dançando. */
public final class ArrastaPeCena implements CenaNoJogo {
	private static final BlockPos AQUI = new BlockPos(0, -60, 8), CAIXA = new BlockPos(0, -60, 3);
	/** GALETO_DANCA=pares,folha... roda só algumas partes. */
	private static final String SO = System.getenv().getOrDefault("GALETO_DANCA", "");
	private static final String[] QUEM = { "taturico:14", "axococo:17", "esporoco:26", "pirococo:33", "cabacoco:20", "frankoco:40", "vagalo:9", "castoroco:8" };
	private Palco palco;

	private static boolean parte(String nome) {
		return SO.isEmpty() || List.of(SO.split(",")).contains(nome);
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.comando("fill -16 -60 -16 24 -50 24 air");
		if (SO.isEmpty() || !SO.equals("folha")) {
			palco.fazerNoServidor(p -> {
				p.setAttached(Plumas.TIPO, Plumas.MESTRES);
				p.setAttached(Moradores.TIPO, Map.of());
				EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
				for (String g : QUEM)
					eq = eq.comCapturado(Palco.galeto(g, p.getRandom()));
				EquipeTreinador.gravar(p, eq);
			});
			palco.conferir(palco.noServidor(p -> PoleiroCena.por(p, AQUI)), "o poleiro entrou");
			morar(0, 6);
			palco.esperarAte(80, () -> palco.noServidor(p -> corpos(p).size()) == 6);
			pares();
			if (parte("chega"))
				chegaDepois();
			if (parte("fim"))
				fim();
			if (parte("noite"))
				noite();
			if (parte("rinha"))
				rinha();
			if (parte("longe"))
				longe();
			palco.comando("setblock 0 -60 3 air");
			palco.comando("fill -16 -60 -16 24 -50 24 air");
			palco.semNinguem();
		}
		if (parte("folha"))
			folha();
		if (SO.contains("fita")) { // os quadros da tira para mostrar ao dono: só quando pedem
			fita("taturico", "axococo", 1.9);
			fita("cabacoco", "pirococo", 3.4);
		}
		palco.comando("time set noon");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	// ---------------------------------------------------------------- atalhos

	private static PoleiroMemoria memoria(ServerPlayer p) {
		return p.level().getBlockEntity(AQUI) instanceof PoleiroMemoria m ? m : null;
	}

	private static List<GaloEntity> corpos(ServerPlayer p) {
		return memoria(p) == null ? List.of() : Moradores.testeCorpos(memoria(p));
	}

	private void morar(int de, int ate) {
		palco.conferir(palco.noServidor(p -> {
			final Vec3 era = p.position();
			p.setPos(0.5, -60, 5.5); // o poleiro só obedece a quem está perto
			boolean todos = true;
			for (int i = de; i < ate; i++)
				todos &= Moradores.atender(p, new Moradores.Morar(AQUI, EquipeTreinador.de(p).todos().get(i).id(), true));
			p.setPos(era);
			return todos;
		}), "moram no poleiro: " + de + " a " + (ate - 1));
	}

	private int dancam() {
		return palco.noServidor(p -> (int) corpos(p).stream().filter(g -> g.danca() != GaloEntity.SEM_DANCA).count());
	}

	private int guiados() {
		return palco.noServidor(p -> (int) corpos(p).stream().filter(GaloEntity::guiado).count());
	}

	/** Quem tromba com outro no caminho desiste em 13 segundos e tenta de novo 10 depois: o limite conta uma segunda chamada. */
	private boolean esperarDancar(int quantos) {
		if (palco.esperarAte(300, () -> dancam() == quantos))
			return true;
		palco.log("demorou: " + palco.noServidor(p -> corpos(p).stream().map(g -> String.format(Locale.ROOT, "%s em %.1f %.1f%s", g.especie(), g.getX(), g.getZ(),
				g.danca() == GaloEntity.SEM_DANCA ? g.guiado() ? " a caminho" : " à toa" : "")).toList()));
		return palco.esperarAte(520, () -> dancam() == quantos);
	}

	/** Uma jukebox com um disco tocando. */
	private void tocar(BlockPos onde) {
		palco.fazerNoServidor(p -> {
			p.level().setBlockAndUpdate(onde, net.minecraft.world.level.block.Blocks.JUKEBOX.defaultBlockState());
			((JukeboxBlockEntity) p.level().getBlockEntity(onde)).setTheItem(new ItemStack(Items.MUSIC_DISC_CAT));
		});
		palco.conferir(palco.noServidor(p -> ((JukeboxBlockEntity) p.level().getBlockEntity(onde)).getSongPlayer().isPlaying()), "o disco está tocando");
	}

	private void tirarDisco() {
		palco.fazerNoServidor(p -> ((JukeboxBlockEntity) p.level().getBlockEntity(CAIXA)).popOutTheItem());
	}

	private void olhar(Vec3 olho, Vec3 alvo) {
		final Vec3 d = alvo.subtract(olho);
		palco.comando("gamemode spectator @p");
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
				-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(3);
	}

	/** Espera o relógio do mundo chegar a este tick da volta. */
	private void esperarFase(int fase) {
		palco.esperarAte(GaloEntity.COMPASSO + 2, () -> palco.noCliente(mc -> mc.level.getGameTime() % GaloEntity.COMPASSO) == fase);
	}

	/** Em que ponto da volta (em ticks) cada um que dança está na tela, menos o que o relógio pede. */
	private String foraDoCompasso() {
		return palco.noCliente(mc -> {
			final StringBuilder ruins = new StringBuilder();
			int vistos = 0;
			for (var e : mc.level.entitiesForRendering())
				if (e instanceof GaloEntity g && g.danca() != GaloEntity.SEM_DANCA) {
					vistos++;
					final var c = g.getAnimatableInstanceCache().getManagerForId(g.getId()).getAnimationControllers().get("movimento");
					final String clipe = c.getCurrentRawAnimation() == null ? "nada" : c.getCurrentRawAnimation().getAnimationStages().get(0).animationName();
					double falta = c.getCurrentAnimationTime() * 20 - mc.level.getGameTime() % GaloEntity.COMPASSO;
					falta -= GaloEntity.COMPASSO * Math.round(falta / GaloEntity.COMPASSO);
					if (!clipe.endsWith(g.danca() == GaloEntity.DANCA_PAR ? ".dancar_par" : ".dancar") || Math.abs(falta) > 2.5)
						ruins.append(String.format(Locale.ROOT, "%s %s %.1f; ", g.especie(), clipe, falta));
				}
			return vistos == 0 ? "ninguém na tela" : ruins.toString();
		});
	}

	/** Cada um que dança tem à frente alguém que dança o espelho, olhando para ele, na distância que os dois corpos pedem. */
	private static String semPar(ServerPlayer p) {
		final StringBuilder ruins = new StringBuilder();
		for (GaloEntity g : corpos(p)) {
			final GaloEntity par = corpos(p).stream().filter(o -> o != g && o.danca() != GaloEntity.SEM_DANCA && o.danca() != g.danca()
					&& Mth.degreesDifferenceAbs(o.getYRot(), g.getYRot() + 180) < 4 && noRumo(g, o)).min(Comparator.comparingDouble(o -> o.distanceTo(g))).orElse(null);
			final double pede = par == null ? 0 : AcessoPoleiro.distanciaDaDanca(g, par);
			if (par == null || Math.abs(par.distanceTo(g) - pede) > 0.45)
				ruins.append(g.especie()).append(par == null ? " sem par" : String.format(Locale.ROOT, " a %.2f de %s, pede %.2f", par.distanceTo(g), par.especie(), pede)).append("; ");
		}
		return ruins.toString();
	}

	private static boolean noRumo(GaloEntity g, GaloEntity o) {
		final double rumo = Math.toDegrees(Math.atan2(o.getZ() - g.getZ(), o.getX() - g.getX())) - 90;
		return Mth.degreesDifferenceAbs((float) rumo, g.getYRot()) < 12;
	}

	// ---------------------------------------------------------------- a dança

	private void pares() {
		palco.esperar(60);
		palco.conferirIgual(0, dancam(), "sem música ninguém dança");
		tocar(CAIXA);
		olhar(new Vec3(-7, -55.5, -3), new Vec3(1, -59, 4.5));
		final long comeco = palco.noServidor(p -> p.level().getGameTime());
		final boolean todos = esperarDancar(6);
		palco.conferir(todos, "com o disco tocando, os seis dançam (" + dancam() + ") em " + (palco.noServidor(p -> p.level().getGameTime()) - comeco) + " ticks");
		palco.conferirIgual("", palco.noServidor(ArrastaPeCena::semPar), "três pares, frente a frente e espelhados");
		palco.conferir(palco.noServidor(p -> {
			final Set<Long> comecos = new HashSet<>();
			corpos(p).forEach(g -> comecos.add(Math.round(g.getBbHeight() * 10.0)));
			return comecos.size() > 3;
		}), "tamanhos diferentes");
		palco.esperar(30);
		palco.conferirIgual("", foraDoCompasso(), "todos no compasso do relógio, cada um com o clipe dele");
		final Vec3 meio = palco.noServidor(p -> corpos(p).stream().map(GaloEntity::position).reduce(Vec3.ZERO, Vec3::add).scale(1 / 6.0));
		olhar(meio.add(-3, 5.2, -6.5), meio.add(0, 0.2, 0));
		for (int i = 0; i < 8; i++) {
			esperarFase(i < 5 ? 8 + i * 15 : i == 5 ? 90 : i == 6 ? 107 : 118);
			palco.foto("pares_lado_" + i);
		}
		olhar(meio.add(0, 9, -2), meio);
		for (int f : new int[] { 10, 50, 90, 107 }) {
			esperarFase(f);
			palco.foto("pares_cima_" + f);
		}
		dePerto(8, 22, 36, 50, 64, 78, 90, 100, 107, 118);
		palco.conferirIgual(6, dancam(), "a dança continua por mais de duas voltas");
		palco.conferirIgual("", foraDoCompasso(), "e ninguém saiu do compasso");
	}

	/** O par dos dois de tamanho médio, visto pelo lado mais livre, nestes ticks da volta. */
	private void dePerto(int... fases) {
		final double[] v = palco.noServidor(p -> {
			final List<GaloEntity> l = corpos(p).stream().filter(g -> g.danca() != GaloEntity.SEM_DANCA).toList();
			final GaloEntity a = l.stream().filter(g -> g.especie().equals("taturico")).findFirst().orElseThrow();
			final GaloEntity b = l.stream().filter(g -> g.danca() != a.danca() && noRumo(a, g)).min(Comparator.comparingDouble(g -> g.distanceTo(a))).orElse(a);
			final Vec3 m = a.position().add(b.position()).scale(0.5), r = b == a ? a.getLookAngle() : b.position().subtract(a.position()).normalize();
			Vec3 olho = null;
			double livre = -1;
			for (int g : new int[] { 55, 125, 235, 305 }) {
				final double c = Math.cos(Math.toRadians(g)), s = Math.sin(Math.toRadians(g));
				final Vec3 o = m.add((r.x * c - r.z * s) * 3.2, 1.5, (r.z * c + r.x * s) * 3.2);
				final double perto = Math.min(o.distanceTo(CAIXA.getBottomCenter()), corpos(p).stream().filter(x -> x != a && x != b).mapToDouble(x -> x.position().distanceTo(o)).min().orElse(9));
				if (perto > livre) {
					livre = perto;
					olho = o;
				}
			}
			return new double[] { olho.x, olho.y, olho.z, m.x, m.y + 0.45, m.z };
		});
		olhar(new Vec3(v[0], v[1], v[2]), new Vec3(v[3], v[4], v[5]));
		for (int f : fases) {
			esperarFase(f);
			palco.foto(String.format("par_perto_%03d", f));
		}
	}

	/** Um sétimo chega e dança sozinho; um oitavo chega e faz par com ele na próxima volta. */
	private void chegaDepois() {
		morar(6, 7);
		palco.conferir(esperarDancar(7), "chegou o sétimo: dança sozinho (" + dancam() + ")");
		palco.conferir(palco.noServidor(ArrastaPeCena::semPar).startsWith("vagalo sem par"), "ele é o que sobrou: " + palco.noServidor(ArrastaPeCena::semPar));
		final Vec3 so = palco.noServidor(p -> corpos(p).stream().filter(g -> g.especie().equals("vagalo")).findFirst().orElseThrow().position());
		final Vec3 fora = so.subtract(CAIXA.getBottomCenter()).multiply(1, 0, 1).normalize();
		olhar(so.add(fora.scale(2.8)).add(0, 1.7, 0), so.add(0, 0.3, 0));
		esperarFase(107);
		palco.foto("sozinho");
		morar(7, 8);
		final boolean todos = esperarDancar(8);
		palco.conferir(todos, "chegou o oitavo (" + dancam() + ")");
		palco.conferirIgual("", palco.noServidor(ArrastaPeCena::semPar), "e faz par com quem estava sozinho");
		olhar(CAIXA.getBottomCenter().add(0, 12, -3), CAIXA.getBottomCenter()); // só quem está na vista é animado
		palco.esperar(12);
		palco.conferirIgual("", foraDoCompasso(), "já no compasso dos outros");
		esperarFase(107);
		palco.foto("oito");
	}

	/** Tiraram o disco: acabam a voltinha, se sacodem e voltam a passear. Depois a caixa é quebrada. */
	private void fim() {
		final int antes = dancam();
		palco.conferir(antes >= 6, "estão dançando antes de tirar o disco (" + antes + ")");
		esperarFase(88);
		tirarDisco();
		palco.esperar(9);
		palco.conferir(dancam() > 0 && dancam() < antes, "quem está na voltinha acaba a voltinha (" + dancam() + " de " + antes + ")");
		palco.esperar(3);
		palco.foto("sacudindo");
		palco.conferir(palco.esperarAte(20, () -> dancam() == 0), "sem música, ninguém dança");
		palco.conferir(palco.esperarAte(40, () -> guiados() == 0), "e todos voltam a passear por conta própria");
		final List<Vec3> onde = palco.noServidor(p -> corpos(p).stream().map(GaloEntity::position).toList());
		Relogio.acelerar(palco, 400);
		palco.conferir(palco.noServidor(p -> {
			int andaram = 0;
			for (int i = 0; i < onde.size(); i++)
				andaram += corpos(p).get(i).position().distanceTo(onde.get(i)) > 0.5 ? 1 : 0;
			return andaram;
		}) >= 3, "e saem andando");

		tocar(CAIXA);
		Relogio.acelerar(palco, 200);
		palco.conferir(palco.esperarAte(400, () -> dancam() >= 6), "outro disco: dançam de novo (" + dancam() + ")");
		palco.comando("setblock 0 -60 3 air destroy");
		palco.conferir(palco.esperarAte(40, () -> dancam() == 0), "quebraram a caixa: acaba a dança");
		palco.conferir(palco.esperarAte(40, () -> guiados() == 0), "e ninguém fica preso");
		palco.comando("kill @e[type=item]");
	}

	/** Anoitece no meio da dança: o poleiro chama todos. */
	private void noite() {
		tocar(CAIXA);
		Relogio.acelerar(palco, 200);
		palco.conferir(palco.esperarAte(400, () -> dancam() >= 6), "dançam no fim do dia (" + dancam() + ")");
		palco.comando("time set 12700");
		palco.conferir(palco.esperarAte(15, () -> dancam() == 0), "anoiteceu: a dança acaba na hora");
		Relogio.acelerar(palco, 900);
		palco.conferir(palco.esperarAte(700, () -> palco.noServidor(p -> corpos(p).stream().allMatch(GaloEntity::isDormindo))), "com o disco ainda tocando, todos dormem: "
				+ palco.noServidor(p -> Moradores.testeCena(memoria(p))));
		palco.conferirIgual(0, dancam(), "ninguém levanta para dançar");
		palco.comando("time set noon");
		Relogio.acelerar(palco, 400);
		palco.conferir(palco.esperarAte(500, () -> dancam() >= 6), "de dia, a música ainda toca e eles voltam a dançar (" + dancam() + ")");
	}

	/** Uma Rinha por perto no meio da dança. */
	private void rinha() {
		if (dancam() == 0) {
			tocar(CAIXA);
			palco.esperarAte(600, () -> dancam() >= 6);
		}
		palco.comando("gamemode survival @p");
		palco.comando("tp @p 0.5 -60 -9.5 180 10"); // de costas para o terreiro: a caixa não fica na mira
		palco.esperar(3);
		palco.conferir(LutaDeTeste.lancarNoIndomado(palco, "vagalo:3"), "começou uma Rinha ao lado do poleiro");
		palco.esperar(15);
		palco.conferirIgual(0, dancam(), "a dança acaba quando começa a Rinha");
		palco.fazerNoServidor(p -> br.galetocraft.rinha.GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.VITORIA));
		palco.esperarAte(500, () -> palco.noServidor(p -> !br.galetocraft.rinha.GerenciadorRinhas.emRinha(p) && !br.galetocraft.rinha.GerenciadorRinhas.emCena(p)));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(palco.esperarAte(700, () -> dancam() >= 6), "acabou a Rinha e o disco continua: voltam a dançar (" + dancam() + ")");
		// o poleiro some com todos dançando
		palco.comando("setblock 0 -60 8 air");
		palco.esperar(5);
		palco.conferirIgual(0L, palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.danca() != GaloEntity.SEM_DANCA).count()), "quebraram o poleiro no meio da dança: ninguém sobra dançando");
		palco.comando("setblock 0 -60 3 air");
		palco.semNinguem();
	}

	/** Um disco longe demais, e um terreiro sem espaço para ninguém. */
	private void longe() {
		palco.comando("gamemode survival @p");
		palco.comando("tp @p 0.5 -60 3.5 0 0");
		palco.fazerNoServidor(p -> p.setAttached(Moradores.TIPO, Map.of()));
		palco.conferir(palco.noServidor(p -> PoleiroCena.por(p, AQUI)), "outro poleiro");
		morar(0, 3);
		palco.esperarAte(80, () -> palco.noServidor(p -> corpos(p).size()) == 3);
		final BlockPos la = AQUI.offset(12, 0, 0);
		tocar(la);
		palco.esperar(60);
		palco.conferirIgual(0, guiados(), "disco a 12 blocos: ninguém larga o que faz");
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(la, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
		palco.comando("fill -2 -60 6 3 -59 6 oak_fence");
		palco.comando("fill -2 -60 10 3 -59 10 oak_fence");
		palco.comando("fill -2 -60 6 -2 -59 10 oak_fence");
		palco.comando("fill 3 -60 6 3 -59 10 oak_fence");
		palco.fazerNoServidor(p -> {
			int i = 0;
			for (GaloEntity g : corpos(p))
				g.snapTo(-0.5 + 1.2 * i++, -60, 7.4, 0, 0);
		});
		tocar(CAIXA.offset(0, 0, -2));
		palco.esperar(240);
		palco.log("no cercado dançam " + dancam() + ", guiados " + guiados());
		palco.foto("cercado");
		palco.comando("setblock 0 -60 1 air");
		palco.conferir(palco.esperarAte(80, () -> guiados() == 0), "cercado apertado: ninguém fica preso");
	}

	// ---------------------------------------------------------------- as 24

	/** Seis por vez, do menor ao maior, em quatro momentos: o passo aberto, a volta do outro pé, de costas na voltinha e a asa no alto. */
	private void folha() {
		palco.comando("gamemode creative @p");
		final List<EntityType<GaloEntity>> especies = ModEntidades.GALOS.stream().sorted(Comparator.comparingDouble(EntityType::getHeight)).toList();
		for (int grupo = 0; grupo * 6 < especies.size(); grupo++) {
			final List<EntityType<GaloEntity>> fila = especies.subList(grupo * 6, Math.min(especies.size(), (grupo + 1) * 6));
			final double alto = fila.getLast().getHeight(), vao = 1.15 * alto + 0.8, longe = 0.42 * vao * fila.size() + 0.4;
			palco.semNinguem();
			palco.comando(String.format(Locale.ROOT, "tp @p 0 -60 %.2f 0 %.1f", 6 - longe, Math.toDegrees(Math.atan2(1.62 - 0.42 * alto, longe))));
			for (int i = 0; i < fila.size(); i++)
				palco.comando(String.format(Locale.ROOT, "summon galetocraft:%s %.2f -60 6 {Rotation:[165f,0f],NoAI:1b}", ModEntidades.id(fila.get(i)),
						((fila.size() - 1) / 2.0 - i) * vao));
			palco.esperar(10);
			palco.fazerNoServidor(p -> Palco.galetos(p).forEach(g -> g.dancar(GaloEntity.DANCA_ABRE)));
			palco.esperar(12);
			palco.conferirIgual("", foraDoCompasso(), "grupo " + (grupo + 1) + ": quem só vê agora já vê no compasso");
			for (int f : new int[] { 9, 49, 90, 107 }) {
				esperarFase(f);
				palco.foto("folha" + (grupo + 1) + "_" + f);
			}
		}
		palco.semNinguem();
	}

	/** Uma volta inteira de um par, quadro a quadro. */
	private void fita(String abre, String par, double longe) {
		palco.semNinguem();
		palco.comando("gamemode spectator @p");
		final double d = palco.noServidor(p -> AcessoPoleiro.distanciaDaDanca(abre, par));
		palco.comando(String.format(Locale.ROOT, "summon galetocraft:%s %.2f -60 8 {Rotation:[-90f,0f],NoAI:1b}", abre, -d / 2));
		palco.comando(String.format(Locale.ROOT, "summon galetocraft:%s %.2f -60 8 {Rotation:[90f,0f],NoAI:1b}", par, d / 2));
		palco.esperar(10);
		palco.fazerNoServidor(p -> Palco.galetos(p).forEach(g -> g.dancar(g.especie().equals(abre) ? GaloEntity.DANCA_ABRE : GaloEntity.DANCA_PAR)));
		olhar(new Vec3(-longe * 0.35, -60 + longe * 0.62, 8 - longe), new Vec3(0, -60 + longe * 0.17, 8));
		palco.esperar(10);
		for (int f = 0; f < GaloEntity.COMPASSO; f += 4) {
			esperarFase(f);
			palco.foto(String.format("fita_%s_%03d", abre, f));
		}
		palco.semNinguem();
	}
}
