package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.registro.ModItens;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.terra.AcessoTerras;
import br.galetocraft.terra.Maravilhas;
import br.galetocraft.terra.Terras;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * GALETO_MUNDO=inteiro: as construções soltas e as terras de cada espécie, nascendo com o terreno. GALETO_TERRAS=maravilhas,terras,chefe
 * escolhe as partes; GALETO_QUAIS=balao,navio escolhe as maravilhas.
 */
public final class TerrasCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (!palco.noServidor(p -> p.level().getServer().getWorldData().worldGenOptions().generateStructures()))
			throw new AssertionError("esta cena pede GALETO_MUNDO=inteiro");
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "time set 3000", "weather clear", "tp @p 0 200 0");
		voar();
		final List<String> partes = List.of(System.getenv().getOrDefault("GALETO_TERRAS", "maravilhas,terras").split(","));
		if (partes.contains("maravilhas"))
			maravilhas();
		if (partes.contains("terras"))
			terras();
		if (partes.contains("invasoes"))
			invasoes();
	}

	/** Muitas invasões, em três terras, de dia e de noite, com um deles dormindo ou não: o chefe e o invasor sempre se acham e brigam. */
	private void invasoes() {
		final List<Terras.Terra> perto = new ArrayList<>(palco.noServidor(p -> AcessoTerras.emVolta((ServerLevel) p.level(), BlockPos.ZERO, 8)).stream().filter(Objects::nonNull).toList());
		perto.sort(java.util.Comparator.comparingDouble(t -> t.centro().distSqr(BlockPos.ZERO)));
		final Set<String> vistas = new HashSet<>();
		for (Terras.Terra t : perto) {
			if (vistas.size() >= 3 || !vistas.add(t.especie()))
				continue;
			final BlockPos c = t.centro();
			Relogio.comandos(palco, "gamerule spawn_mobs true", "gamemode creative @p", "time set 3000");
			ir(c, 5, 60);
			palco.comando("tp @p " + (c.getX() + 0.5) + " " + (c.getY() + 14) + " " + (c.getZ() - 24));
			voar();
			final String nome = "invasoes_" + t.especie();
			palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> AcessoTerras.chefe((ServerLevel) p.level(), t) != null)), nome + ": o chefe chegou");
			int brigaram = 0;
			final int vezes = 6;
			for (int i = 0; i < vezes; i++) {
				if (i == vezes / 2)
					palco.comando("time set 18000");
				final boolean dorme = i % 2 == 0;
				palco.conferir(palco.noServidor(p -> AcessoTerras.invadir((ServerLevel) p.level(), t)), nome + " " + i + ": há invasão");
				if (!palco.esperarAte(200, () -> palco.noServidor(p -> AcessoTerras.invasor((ServerLevel) p.level(), t) != null))) {
					palco.conferir(false, nome + " " + i + ": o invasor chega");
					continue;
				}
				palco.fazerNoServidor(p -> {
					final GaloEntity ele = AcessoTerras.invasor((ServerLevel) p.level(), t);
					if (dorme)
						ele.setDormindo(true);
				});
				final boolean sim = palco.esperarAte(900, () -> palco.noServidor(p -> {
					final GaloEntity ele = AcessoTerras.invasor((ServerLevel) p.level(), t), chefe = AcessoTerras.chefe((ServerLevel) p.level(), t);
					return ele != null && chefe != null && br.galetocraft.mato.vida.BrigaGoal.testeComoVai(ele).startsWith("LUTA") && ele.brigando() && chefe.brigando();
				}));
				palco.log(nome + " " + i + ": " + (sim ? "brigam" : "NÃO BRIGAM") + ", " + palco.noServidor(p -> {
					final GaloEntity ele = AcessoTerras.invasor((ServerLevel) p.level(), t), chefe = AcessoTerras.chefe((ServerLevel) p.level(), t);
					return ele == null || chefe == null ? "falta um deles" : ele.especie() + " em " + ele.blockPosition().toShortString() + (ele.isDormindo() ? " dormindo" : "") + (ele.isInWater() ? " na água" : "") + (ele.isAssustado() ? " assustado" : "")
							+ ", chefe em " + chefe.blockPosition().toShortString() + (chefe.isDormindo() ? " dormindo" : "") + ", " + br.galetocraft.mato.vida.BrigaGoal.testeComoVai(ele);
				}));
				if (sim)
					brigaram++;
				if (i == 0)
					palco.foto(nome);
				palco.fazerNoServidor(p -> AcessoTerras.outraInvasao((ServerLevel) p.level(), t));
				palco.esperar(30);
			}
			palco.conferirIgual(vezes, brigaram, nome + ": o chefe e o invasor sempre se acham");
		}
		palco.conferirIgual(3, vistas.size(), "três terras diferentes");
	}

	private void voar() {
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
		});
	}

	/** Leva o jogador para o alto deste ponto e espera o terreno. */
	private void ir(BlockPos c, int raio, int altura) {
		VilaCena.desenharLonge(palco, raio + 3);
		palco.comando("tp @p " + c.getX() + " " + (c.getY() + altura) + " " + c.getZ());
		palco.carregar(c.getX() - raio * 16, c.getZ() - raio * 16, c.getX() + raio * 16, c.getZ() + raio * 16);
		palco.chegar();
		voar();
	}

	private void olhar(double x, double y, double z, BlockPos para, String nome) {
		final int chao = palco.noServidor(p -> p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, (int) x, (int) z));
		palco.comando(String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f facing %d %d %d", x, Math.max(y, chao + 2), z, para.getX(), para.getY(), para.getZ()));
		palco.chegar();
		voar();
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(20);
		final int[] pronto = {0};
		palco.esperarAte(300, () -> (pronto[0] = palco.noCliente(mc -> mc.levelRenderer.hasRenderedAllSections()) ? pronto[0] + 1 : 0) >= 8); // um pedaço que acaba de chegar abre a vista para o seguinte
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	private void maravilhas() {
		final String so = System.getenv("GALETO_QUAIS");
		int achadas = 0;
		for (String qual : so == null ? Maravilhas.TODAS : List.of(so.split(","))) {
			final Pair<BlockPos, Holder<Structure>> onde = palco.noServidor(p -> {
				final ServerLevel m = (ServerLevel) p.level();
				final Holder<Structure> ela = m.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, GaletocraftMod.id("maravilha_" + qual)));
				return m.getChunkSource().getGenerator().findNearestMapStructure(m, HolderSet.direct(ela), BlockPos.ZERO, 40, false);
			});
			palco.conferir(onde != null, qual + ": existe uma a menos de dez mil blocos do começo");
			if (onde == null)
				continue;
			final BlockPos la = onde.getFirst();
			ir(new BlockPos(la.getX(), 100, la.getZ()), 3, 60);
			final BoundingBox caixa = palco.noServidor(p -> {
				final Structure ela = p.level().registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(GaletocraftMod.id("maravilha_" + qual));
				final StructureStart s = ((ServerLevel) p.level()).structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(la), e -> e == ela).stream().findFirst().orElse(null);
				// a caixa da construção inteira leva 12 blocos de folga em volta quando o terreno se ajeita a ela: aqui, só as peças
				return s == null ? null : BoundingBox.encapsulatingBoxes(s.getPieces().stream().map(x -> x.getBoundingBox()).toList()).orElseThrow();
			});
			palco.conferir(caixa != null, qual + ": nasceu onde a busca disse, " + la.toShortString());
			if (caixa == null)
				continue;
			final int[] conta = palco.noServidor(p -> {
				int baus = 0, folhas = 0, agua = 0;
				for (BlockPos b : BlockPos.betweenClosed(caixa.minX(), caixa.minY(), caixa.minZ(), caixa.maxX(), caixa.maxY(), caixa.maxZ())) {
					if (p.level().getBlockEntity(b) instanceof RandomizableContainerBlockEntity c && c.getLootTable() != null)
						baus++;
					if (p.level().getBlockState(b).getBlock() instanceof LeavesBlock && !p.level().getBlockState(b).getValue(LeavesBlock.PERSISTENT))
						folhas++;
					if (!p.level().getFluidState(b).isEmpty())
						agua++;
				}
				return new int[] { baus, folhas, agua };
			});
			palco.log(qual + " em " + la.toShortString() + " (" + palco.noServidor(p -> p.level().getBiome(la).getRegisteredName()) + "): " + conta[0] + " baú, " + conta[1] + " folhas do Minecraft, " + conta[2] + " de água");
			palco.conferir(conta[0] >= 1, qual + ": tem baú com prêmio");
			palco.conferir(conta[1] <= 25, qual + ": nenhuma árvore do Minecraft nasceu dentro");
			final BlockPos meio = caixa.getCenter();
			final int larg = Math.max(caixa.getXSpan(), Math.max(caixa.getZSpan(), caixa.getYSpan()));
			olhar(meio.getX() + larg * 1.1, meio.getY() + larg * 0.6, meio.getZ() - larg * 1.1, meio, qual + "_alto");
			final int antes = palco.noServidor(p -> Maravilhas.quantas(p));
			olhar(meio.getX() - larg * 0.95, caixa.minY() + 2.5, meio.getZ() - larg * 0.8, meio, qual + "_chao");
			palco.comando("tp @p " + meio.getX() + " " + caixa.maxY() + " " + meio.getZ());
			palco.esperar(25);
			achadas++;
			palco.conferirIgual(antes + 1, palco.noServidor(p -> Maravilhas.quantas(p)), qual + ": chegar nela conta como achado");
			palco.foto(qual + "_achou");
		}
		if (so == null) {
			palco.conferirIgual(Maravilhas.TODAS.size(), achadas, "as treze nascem no mundo");
			palco.conferir(palco.noServidor(p -> p.getInventory().contains(s -> s.is(ModItens.PENAS_ESPECIAIS.get(br.galetocraft.captura.PenaEspecial.MESTRA)))), "achou todas: ganhou a Pena Mestra");
		}
	}

	private void terras() {
		final long antes = System.nanoTime();
		final List<Terras.Terra> todas = palco.noServidor(p -> AcessoTerras.emVolta((ServerLevel) p.level(), BlockPos.ZERO, 8));
		final List<Terras.Terra> ha = todas.stream().filter(Objects::nonNull).toList();
		final Map<String, Integer> especies = new TreeMap<>();
		ha.forEach(t -> especies.merge(t.especie(), 1, Integer::sum));
		palco.log(String.format(Locale.ROOT, "%d terras em %d quadrados, %.1f ms cada; %s", ha.size(), todas.size(), (System.nanoTime() - antes) / 1e6 / todas.size(), especies));
		palco.conferir(ha.size() >= todas.size() / 5, "há terras por todo lado: " + ha.size());
		palco.conferir(especies.size() >= 8, "de muitas espécies: " + especies.size());
		final List<Terras.Terra> perto = new ArrayList<>(ha);
		perto.sort(java.util.Comparator.comparingDouble(t -> t.centro().distSqr(BlockPos.ZERO)));
		final Set<String> vistas = new HashSet<>();
		for (Terras.Terra t : perto)
			if (vistas.size() < 3 && vistas.add(t.especie()))
				terra(t, vistas.size() == 1);
	}

	private void terra(Terras.Terra t, boolean brigar) {
		final BlockPos c = t.centro();
		final String nome = "terra_" + t.especie();
		Relogio.comandos(palco, "gamerule spawn_mobs true", "gamerule galetocraft:visitas_por_jogador 10", "gamemode creative @p");
		ir(c, 5, 60);
		palco.log(nome + " em " + c.toShortString() + ", " + palco.noServidor(p -> p.level().getBiome(c).getRegisteredName()));
		final int pedras = palco.noServidor(p -> {
			int n = 0;
			for (BlockPos b : BlockPos.betweenClosed(c.offset(-12, 4, -14), c.offset(12, 26, 14)))
				if (!p.level().getBlockState(b).isAir())
					n++;
			return n;
		});
		palco.conferir(pedras > 300, nome + ": a estátua está lá, " + pedras + " blocos");
		olhar(c.getX() + 32, c.getY() + 26, c.getZ() - 40, c.above(9), nome + "_alto");
		olhar(c.getX() + 9, c.getY() + 3, c.getZ() - 33, c.above(9), nome + "_chao");
		palco.foto(nome + "_letreiro");
		// em cima do terreiro, e não na água que pode haver em volta
		palco.comando("tp @p " + (c.getX() + 0.5) + " " + (c.getY() + 3) + " " + (c.getZ() - 13.5));
		palco.comando("gamemode survival @p");
		palco.esperar(1200);
		final Map<String, Integer> quem = palco.noServidor(p -> {
			final Map<String, Integer> m = new TreeMap<>();
			Visitas.doJogador(p).forEach(g -> m.merge(g.especie(), 1, Integer::sum));
			return m;
		});
		final int total = quem.values().stream().mapToInt(Integer::intValue).sum();
		palco.log(nome + ": " + quem);
		palco.conferir(total >= 12 && quem.getOrDefault(t.especie(), 0) >= total * 0.5, nome + ": a maioria é do dono da terra");
		final UUID chefe = palco.noServidor(p -> {
			final GaloEntity g = AcessoTerras.chefe((ServerLevel) p.level(), t);
			return g == null ? null : g.getUUID();
		});
		palco.conferir(chefe != null, nome + ": o chefe está no terreiro");
		if (chefe == null)
			return;
		palco.fazerNoServidor(p -> {
			final GaloEntity g = RinhaNoPalco.achar(p, chefe);
			palco.log("o chefe: nível " + g.individuo().nivel() + ", " + g.getBbHeight() + " de altura, em " + g.blockPosition().toShortString());
			palco.conferir(g.getScale() > 1.5f, nome + ": o chefe é gigante");
		});
		palco.comando("gamemode creative @p");
		RinhaNoPalco.mirar(palco, chefe, 6);
		palco.esperar(10);
		semAmontoar(nome, chefe);
		palco.foto(nome + "_chefe");
		if (!brigar) {
			if (!invadida)
				invasao(t, nome, chefe);
			return;
		}
		palco.comando("gamemode survival @p");
		palco.bando("wukoco:50");
		final int graos = palco.noServidor(p -> p.getInventory().countItem(ModItens.GRAOS));
		RinhaNoPalco.mirar(palco, chefe, 4);
		palco.conferir(RinhaNoPalco.vencer(palco, chefe), nome + ": venceu o chefe");
		palco.esperar(40);
		palco.foto(nome + "_venceu");
		palco.conferir(palco.noServidor(p -> AcessoTerras.amigo(p, t)), nome + ": a terra ficou amiga");
		palco.conferir(palco.noServidor(p -> p.getInventory().countItem(ModItens.GRAOS)) >= graos + 50, nome + ": e deu o prêmio");
		palco.esperar(400);
		palco.conferir(palco.noServidor(p -> {
			final GaloEntity g = AcessoTerras.chefe((ServerLevel) p.level(), t);
			return g == null || g.getUUID().equals(chefe);
		}), nome + ": outro chefe só amanhã");
	}

	private boolean invadida;

	/** Um forasteiro chega para tomar a terra, briga com o chefe até alguém ajudar, e quem o expulsa vira amigo dela. */
	private void invasao(Terras.Terra t, String nome, UUID chefe) {
		invadida = true;
		palco.conferir(palco.noServidor(p -> AcessoTerras.invadir((ServerLevel) p.level(), t)), nome + ": há um dia de invasão");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> AcessoTerras.invasor((ServerLevel) p.level(), t) != null)), nome + ": o invasor chega");
		final UUID ele = palco.noServidor(p -> AcessoTerras.invasor((ServerLevel) p.level(), t).getUUID());
		palco.foto(nome + "_invasao");
		palco.log(nome + ": " + palco.noServidor(p -> {
			final GaloEntity g = RinhaNoPalco.achar(p, ele);
			return "o invasor é " + g.especie() + " \"" + g.apelidoDoMato() + "\", nível " + g.individuo().nivel() + ", tamanho " + g.getScale();
		}));
		palco.conferir(palco.esperarAte(500, () -> palco.noServidor(p -> RinhaNoPalco.achar(p, ele).brigando() && RinhaNoPalco.achar(p, chefe).brigando())), nome + ": ele e o chefe trocam golpes");
		palco.fazerNoServidor(p -> {
			final GaloEntity a = RinhaNoPalco.achar(p, ele), b = RinhaNoPalco.achar(p, chefe);
			final net.minecraft.world.phys.Vec3 meio = a.position().lerp(b.position(), 0.5), lado = b.position().subtract(a.position()).multiply(1, 0, 1).normalize().yRot((float) Math.PI / 2).scale(11);
			p.teleportTo(meio.x + lado.x, meio.y + 2, meio.z + lado.z);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, meio.add(0, 1.6, 0));
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		voar();
		for (int i = 1; i <= 3; i++) {
			palco.esperar(24);
			palco.foto(nome + "_invasao_briga" + i);
		}
		palco.conferir(palco.esperarAte(700, () -> palco.noServidor(p -> !RinhaNoPalco.achar(p, ele).brigando())), nome + ": eles param para respirar");
		palco.conferir(palco.noServidor(p -> AcessoTerras.invasor((ServerLevel) p.level(), t) != null && AcessoTerras.chefe((ServerLevel) p.level(), t) != null), nome + ": e nenhum dos dois cede sozinho");
		palco.comando("gamemode survival @p");
		palco.bando("wukoco:50");
		palco.conferir(!palco.noServidor(p -> AcessoTerras.amigo(p, t)), nome + ": ainda não é amiga");
		final int graos = palco.noServidor(p -> p.getInventory().countItem(ModItens.GRAOS));
		RinhaNoPalco.mirar(palco, ele, 4);
		palco.conferir(RinhaNoPalco.vencer(palco, ele), nome + ": expulsou o invasor");
		palco.esperar(40);
		palco.foto(nome + "_invasao_fim");
		palco.conferir(palco.noServidor(p -> AcessoTerras.amigo(p, t)), nome + ": quem ajudou vira amigo da terra");
		palco.conferir(palco.noServidor(p -> p.getInventory().countItem(ModItens.GRAOS)) >= graos + 30, nome + ": e ganha o prêmio");
		palco.esperar(200);
		palco.conferir(palco.noServidor(p -> AcessoTerras.invasor((ServerLevel) p.level(), t) == null && AcessoTerras.chefe((ServerLevel) p.level(), t) != null), nome + ": o chefe continua ali, e mais ninguém invade hoje");
	}

	/** O chefe tem a guarda dele em volta, e ninguém fica por cima de ninguém. */
	private void semAmontoar(String nome, UUID chefe) {
		int medidas = 0, colados = 0;
		double soma = 0;
		for (int i = 0; i < 20; i++) {
			palco.esperar(20);
			final List<Double> d = palco.noServidor(p -> {
				final GaloEntity c = RinhaNoPalco.achar(p, chefe);
				return c == null ? List.<Double>of() : p.level().getEntitiesOfClass(GaloEntity.class, c.getBoundingBox().inflate(24), g -> g != c && g.selvagem() && g.isAlive() && g.brincadeira == null)
						.stream().map(g -> (double) c.distanceTo(g) - c.getBbWidth() / 2 - g.getBbWidth() / 2).toList();
			});
			medidas += d.size();
			colados += (int) d.stream().filter(x -> x < 1.5).count();
			soma += d.stream().mapToDouble(x -> x).sum();
		}
		palco.conferir(colados <= medidas * 0.1, String.format(java.util.Locale.ROOT, "%s: ninguém encostado no chefe: %d de %d vezes; em média a %.1f blocos", nome, colados, medidas, medidas == 0 ? 0 : soma / medidas));
	}
}
