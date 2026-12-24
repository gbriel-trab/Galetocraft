package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.passagem.Passagem;
import br.galetocraft.vila.passagem.ViajanteEntity;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GALETO_MUNDO=normal: gente de passagem em chão de verdade, com morro, árvore, rio e mar. Em quantas tentativas alguém acha caminho
 * até o jogador, quanto cada uma custa ao servidor, se ele chega, onde arma e se vai embora. GALETO_PASSAGEM=campo,rio... escolhe os
 * lugares.
 */
public final class PassagemNoMundoCena implements CenaNoJogo {
	private record Lugar(String nome, ResourceKey<Biome> bioma, boolean agua, int hora) {}

	private static final List<Lugar> LUGARES = List.of(new Lugar("campo", Biomes.PLAINS, false, 2500), new Lugar("rio", Biomes.RIVER, true, 9000),
			new Lugar("mata", Biomes.FOREST, false, 3500), new Lugar("praia", Biomes.BEACH, true, 1500), new Lugar("cerrado", Biomes.SAVANNA, false, 8500));
	private static final List<String> SO = Arrays.stream(System.getenv().getOrDefault("GALETO_PASSAGEM", "").split(",")).filter(s -> !s.isEmpty()).toList();
	/** O jogo tenta a cada dez segundos: em quinze tentativas são dois minutos e meio de espera. */
	private static final int TENTATIVAS = 15;

	private Palco palco;
	private ViajanteEntity ele;
	private int pedidos, chegaram;

	@Override
	public void rodar(Palco palco) {
		if (palco.noServidor(p -> p.level().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().size() < 2))
			throw new AssertionError("esta cena pede GALETO_MUNDO=normal");
		this.palco = palco;
		final int vista = palco.noCliente(mc -> mc.options.renderDistance().get());
		palco.fazerNoCliente(mc -> mc.options.renderDistance().set(7));
		for (Lugar l : LUGARES)
			if (SO.isEmpty() || SO.contains(l.nome()))
				visitar(l);
		palco.conferir(chegaram >= pedidos - 1, "quase sempre ele chega: " + chegaram + " de " + pedidos);
		palco.fazerNoServidor(Passagem::testeEsquecer);
		palco.fazerNoCliente(mc -> mc.options.renderDistance().set(vista));
	}

	private void visitar(Lugar l) {
		final BlockPos aqui = achar(l);
		palco.conferir(aqui != null, l.nome() + ": há onde ficar de pé neste mundo");
		if (aqui == null)
			return;
		Relogio.comandos(palco, "tp @p " + aqui.getX() + ".5 " + aqui.getY() + " " + aqui.getZ() + ".5 0 0");
		palco.fazerNoServidor(p -> p.setGameMode(GameType.SURVIVAL));
		palco.acordar(48);
		palco.esperar(50);
		for (Oficio quem : l.agua() ? List.of(Oficio.REGATAO, Oficio.MASCATE) : List.of(Oficio.MASCATE)) {
			Relogio.comandos(palco, "time set " + l.hora(), "tp @p " + aqui.getX() + ".5 " + aqui.getY() + " " + aqui.getZ() + ".5 0 0");
			palco.fazerNoServidor(Passagem::testeEsquecer);
			palco.esperar(50);
			receber(l, quem);
			palco.semNinguem();
		}
		if (!l.agua())
			feira(l, aqui);
	}

	/** Um sino posto em chão torto: a feira só usa os cantos planos, e todos chegam ao deles. */
	private void feira(Lugar l, BlockPos aqui) {
		Relogio.comandos(palco, "time set 2000", "tp @p " + aqui.getX() + ".5 " + aqui.getY() + " " + aqui.getZ() + ".5 0 0");
		palco.fazerNoServidor(Passagem::testeEsquecer);
		palco.esperar(50);
		final BlockPos sino = palco.noServidor(p -> Estrada.chao((ServerLevel) p.level(), aqui.getX() + 3, aqui.getZ() + 4));
		palco.comando("setblock " + sino.getX() + " " + sino.getY() + " " + sino.getZ() + " minecraft:bell[facing=north,attachment=floor]");
		palco.esperar(5);
		final int vem = FeiraNoPalco.abrir(palco, sino);
		if (vem == 0) {
			palco.log(l.nome() + ": em volta deste sino não há dois cantos planos");
			return;
		}
		palco.conferir(PassagemCena.correrAte(palco, 6000, () -> palco.noServidor(p -> {
			final List<ViajanteEntity> f = Passagem.testeFeirantes((ServerLevel) p.level(), sino);
			return f.size() == vem && f.stream().allMatch(v -> Passagem.testeMomento(v).equals("VENDENDO"));
		})), l.nome() + ": a feira toda armada, com " + vem + " barracas");
		FeiraNoPalco.conferirCantos(palco, sino, vem);
		final Vec3 s = Vec3.atCenterOf(sino);
		FeiraNoPalco.deCima(palco, l.nome() + "_feira_1", s.add(9, 8, 8), s);
		FeiraNoPalco.deCima(palco, l.nome() + "_feira_2", s.add(-8, 5, 6), s);
		palco.comando("time set 11050");
		palco.conferir(PassagemCena.correrAte(palco, 5200, () -> palco.noServidor(p -> PassagemCena.doMundo(p).isEmpty())), l.nome() + ": e todos vão embora");
	}

	/** Procura em volta de alguns pontos até um deles servir: há rio seco e praia de pedra. */
	private BlockPos achar(Lugar l) {
		palco.fazerNoServidor(p -> p.setGameMode(GameType.SPECTATOR));
		for (int[] de : new int[][] { { 0, 0 }, { 900, 300 }, { -900, 700 }, { 300, -1400 } }) {
			final BlockPos bioma = palco.noServidor(p -> {
				final Pair<BlockPos, Holder<Biome>> dele = ((ServerLevel) p.level()).findClosestBiome3d(b -> b.is(l.bioma()), new BlockPos(de[0], 63, de[1]), 6400, 32, 64);
				return dele == null ? null : dele.getFirst();
			});
			if (bioma == null)
				continue;
			Relogio.comandos(palco, "weather clear", "time set " + l.hora(), "tp @p " + bioma.getX() + ".5 130 " + bioma.getZ() + ".5 0 40");
			palco.acordar(48);
			final BlockPos aqui = palco.noServidor(p -> chaoPerto((ServerLevel) p.level(), bioma, l.agua()));
			palco.log(l.nome() + " em " + bioma.toShortString() + (aqui == null ? ": não serve" : ": em pé em " + aqui.toShortString()));
			if (aqui != null)
				return aqui;
		}
		return null;
	}

	private void receber(Lugar l, Oficio quem) {
		ele = null;
		double pior = 0, soma = 0;
		int i = 0;
		for (; i < TENTATIVAS && ele == null; i++) {
			final long t = System.nanoTime();
			final double[] ms = { 0 };
			ele = palco.noServidor(p -> {
				final long antes = System.nanoTime();
				final ViajanteEntity v = Passagem.testeTrazer(p, quem);
				ms[0] = (System.nanoTime() - antes) / 1e6;
				return v;
			});
			pior = Math.max(pior, ms[0]);
			soma += ms[0];
			palco.comando("execute as @p at @s run tp @s ~ ~ ~ ~47 0"); // quem está por ali olha em volta
			palco.esperar(1);
		}
		palco.log(String.format(Locale.ROOT, "%s, %s: %s na tentativa %d; a mais demorada levou %.1f ms, em média %.1f", l.nome(), quem.id(), ele == null ? "não veio" : "veio", i, pior, soma / i));
		pedidos++;
		if (ele == null)
			return;
		final String nome = l.nome() + "_" + quem.id();
		final double longe = distancia();
		PassagemCena.correrAte(palco, 1500, () -> distancia() < 26 || !anda());
		PassagemCena.olhar(palco, ele);
		palco.esperar(8);
		palco.foto(nome + "_1_vindo");
		PassagemCena.correrAte(palco, 900, () -> distancia() < 13 || !anda());
		PassagemCena.olhar(palco, ele);
		palco.esperar(4);
		palco.foto(nome + "_2_perto");
		foto(nome + "_3_de_lado", 60, 6, 0.6);
		final boolean chegou = PassagemCena.correrAte(palco, 2400, () -> ele.isRemoved() || Passagem.testeMomento(ele).equals("VENDENDO")) && !ele.isRemoved();
		palco.log(nome + ": surgiu a " + longe + (chegou ? " e vende a " + distancia() : " e não chegou: " + Passagem.testeMomento(ele) + " a " + distancia()));
		if (!chegou)
			return;
		if (quem == Oficio.MASCATE)
			palco.conferir(palco.noServidor(p -> ele.isPassenger() || PassagemCena.aVista(ele, PassagemCena.cargueiro(p))), nome + ": ninguém fica atrás das panelas" + (ele.isPassenger() ? " (vende da sela)" : ""));
		palco.conferir(distancia() < (quem == Oficio.REGATAO ? 22 : 14), nome + ": chega perto (" + distancia() + ")");
		chegaram++;
		foto(nome + "_4_vendendo", quem == Oficio.REGATAO ? 75 : 25, quem == Oficio.REGATAO ? 5.5 : 5, 0.9);
		palco.comando("time set 11050");
		palco.conferir(PassagemCena.correrAte(palco, 900, () -> Passagem.testeMomento(ele).equals("PARTINDO")), nome + ": às cinco se apronta");
		palco.esperar(14);
		PassagemCena.olhar(palco, ele);
		palco.foto(nome + "_5_tchau");
		int ticks = 0;
		for (; ticks < 5200 && !ele.isRemoved(); ticks += 40) {
			if (ticks == 1200) // meia hora olhando para ele e depois a vida segue
				palco.comando("execute as @p at @s run tp @s ~ ~ ~ ~180 0");
			Relogio.acelerar(palco, 40);
		}
		palco.conferir(ele.isRemoved(), nome + ": vai embora (em " + ticks / 20 + " segundos, a " + distancia() + ")");
		palco.conferir(palco.noServidor(p -> PassagemCena.doMundo(p).isEmpty()), nome + ": e ninguém fica");
	}

	private boolean anda() {
		return !ele.isRemoved() && Passagem.testeMomento(ele).equals("CHEGANDO");
	}

	private double distancia() {
		return palco.noServidor(p -> Math.round(ele.distanceTo(p) * 10) / 10.0);
	}

	/** Um chão firme perto daqui, e com água a poucos passos se é para esperar a canoa. */
	private static BlockPos chaoPerto(ServerLevel m, BlockPos meio, boolean agua) {
		for (int raio = 0; raio <= 40; raio++)
			for (int g = 0; g < 360; g += 15) {
				final BlockPos p = Estrada.chao(m, meio.getX() + (int) (Math.cos(Math.toRadians(g)) * raio), meio.getZ() + (int) (Math.sin(Math.toRadians(g)) * raio));
				if (Estrada.chaoFirme(m, p) && m.canSeeSky(p) && m.getBlockState(p).getCollisionShape(m, p).isEmpty() && (!agua || aguaPerto(m, p)))
					return p;
			}
		return null;
	}

	private static boolean aguaPerto(ServerLevel m, BlockPos p) {
		int n = 0;
		for (int x = -7; x <= 7; x++)
			for (int z = -7; z <= 7; z++)
				if (m.getFluidState(new BlockPos(p.getX() + x, m.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX() + x, p.getZ() + z) - 1, p.getZ() + z)).is(FluidTags.WATER))
					n++;
		return n > 40;
	}

	// ---------------------------------------------------------------- as fotos

	private void foto(String nome, double graus, double longe, double alto) {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		// do lado em que não há nada na frente
		final double lado = palco.noServidor(p -> {
			for (double g : new double[] { graus, -graus, graus + 25, -graus - 25, graus - 25, 25 - graus, graus + 60, -graus - 60 }) {
				final Vec3 meio = ele.position().add(0, ele.isPassenger() ? 0.1 : 1, 0), olho = meio.add(Vec3.directionFromRotation(0, ele.getYRot() + (float) g).scale(longe)).add(0, alto, 0);
				if (p.level().clip(new ClipContext(olho, meio, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS
						&& p.level().getBlockState(BlockPos.containing(olho)).isAir())
					return g;
			}
			return graus;
		});
		PassagemCena.fotografar(palco, ele, nome, longe, lado, alto);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.esperar(3);
	}
}
