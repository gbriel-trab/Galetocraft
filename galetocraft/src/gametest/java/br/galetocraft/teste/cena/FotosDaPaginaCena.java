package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mestre.MestreEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** As fotos posadas da página do mod (PAGINA_DO_MOD.md), num mundo de verdade: GALETO_MUNDO=inteiro (GALETO_QUAIS=verdejar,granizo… só essas). Galetos parados diante da casa de um Mestre, sem a tela por cima. */
public final class FotosDaPaginaCena implements CenaNoJogo {
	private static final List<String> GRANDES = List.of("cocorvolt", "cocorion", "esporoco", "pirococo", "cocorrego", "cocorak", "cisnevao", "corveu");
	private static final List<String> PEQUENOS = List.of("trovim", "ventisco", "oleana", "cinerim", "marulino", "dunico", "cisneve", "corvino");
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (!palco.noServidor(p -> p.level().getServer().getWorldData().worldGenOptions().generateStructures()))
			throw new AssertionError("esta cena pede GALETO_MUNDO=inteiro");
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "weather clear", "tp @p 0 200 0"); // quem só espia não acorda o dono da casa
		voar();
		palco.fazerNoCliente(mc -> mc.options.fov().set(50));
		casa("terreiro", 1000, (centro, rumo, lado) -> {
			fila(GRANDES, 2.05, 2.6, centro, rumo, lado);
			fila(PEQUENOS, 1.55, -0.9, centro, rumo, lado);
		}, new double[][] { { 0, 13.5, 2.6, 2.4 }, { -5, 13, 4.2, 1.9 }, { 4, 9, 1.4, 2.2 } });
		casa("verdejar", 2500, (centro, rumo, lado) -> {
			final List<String> quem = List.of("castoroco", "mariposoco", "esporoco", "cabacoco", "libeloco", "oleana", "espinhoco");
			final double[][] onde = { { -4.6, 1.5, 25 }, { -2.2, 3.4, -20 }, { 0.6, 2.6, 5 }, { 3.6, 3.2, 40 }, { -1.6, -0.6, -35 }, { 1.7, -1.2, 10 }, { 4.9, 0.2, -30 } };
			for (int i = 0; i < quem.size(); i++)
				um(quem.get(i), centro.add(lado.scale(onde[i][0])).add(rumo.scale(onde[i][1])), rumo, onde[i][2]);
		}, new double[][] { { 0, 12, 2.2, 3 }, { 5, 11, 3.4, 3 } });
		casa("granizo", 2500, (centro, rumo, lado) -> {
			um("cisnevao", centro.add(rumo.scale(0.5)), rumo, -15);
			um("cisneve", centro.add(lado.scale(-2.6)).subtract(rumo.scale(0.8)), rumo, 25);
			um("cisneve", centro.add(lado.scale(2.4)).subtract(rumo.scale(1.4)), rumo, -30);
		}, new double[][] { { -3, 10, 1.5, 4.6 }, { 4, 9, 1.5, 4.2 } });
		casa("penumbra", 13600, (centro, rumo, lado) -> {
			um("corveu", centro.add(lado.scale(-1.4)), rumo, 20);
			um("corvino", centro.add(lado.scale(1.9)).subtract(rumo.scale(1)), rumo, -20);
		}, new double[][] { { 0, 12, 1.8, 5 }, { -4, 9, 1.4, 4.2 } });
		palco.fazerNoCliente(mc -> mc.options.fov().set(70));
	}

	private void voar() {
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = p.getAbilities().mayfly;
			p.onUpdateAbilities();
		});
	}

	private interface Pose {
		void montar(Vec3 centro, Vec3 rumo, Vec3 lado);
	}

	private void casa(String slug, int hora, Pose pose, double[][] vistas) {
		if (!System.getenv().getOrDefault("GALETO_QUAIS", slug).contains(slug))
			return;
		final BlockPos la = palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			return m.getChunkSource().getGenerator().findNearestMapStructure(m, HolderSet.direct(m.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE,
					GaletocraftMod.id("casa_de_mestre_" + slug)))), BlockPos.ZERO, 40, false).getFirst();
		});
		VilaCena.desenharLonge(palco, 9);
		palco.comando("time set " + hora);
		palco.comando("tp @p " + la.getX() + " 130 " + la.getZ());
		palco.carregar(la.getX() - 64, la.getZ() - 64, la.getX() + 64, la.getZ() + 64);
		palco.chegar();
		voar();
		final BlockPos cumeeira = palco.noServidor(p -> {
			final var ela = p.level().registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(GaletocraftMod.id("casa_de_mestre_" + slug));
			return ((ServerLevel) p.level()).structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(la), e -> e == ela).stream().findFirst().map(x -> x.getBoundingBox())
					.map(c -> new BlockPos(c.getCenter().getX(), c.maxY() + 2, c.getCenter().getZ())).orElse(la);
		});
		palco.comando("tp @p " + cumeeira.getX() + " " + cumeeira.getY() + " " + cumeeira.getZ()); // o dono só aparece para quem chega na casa
		voar();
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> dono(p, slug) != null)), slug + ": a casa está lá");
		final MestreEntity.Casa casa = palco.noServidor(p -> dono(p, slug) == null ? null : dono(p, slug).casa());
		if (casa == null)
			return;
		final Vec3 rumo = casa.paraCasa(), lado = new Vec3(-rumo.z, 0, rumo.x), centro = casa.terreiro();
		pose.montar(centro, rumo, lado);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (int i = 0; i < vistas.length; i++) {
			final double[] v = vistas[i];
			final Vec3 de = centro.subtract(rumo.scale(v[1])).add(lado.scale(v[0])), alvo = centro.add(rumo.scale(3)).add(0, v[3], 0);
			final int chao = palco.noServidor(p -> p.level().getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(de.x), (int) Math.floor(de.z)));
			palco.comando(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f facing %.2f %.2f %.2f", de.x, Math.max(centro.y + v[2], chao + 1.2) - 1.62, de.z, alvo.x, alvo.y, alvo.z));
			palco.chegar();
			voar();
			final int[] pronto = {0};
			palco.esperarAte(300, () -> (pronto[0] = palco.noCliente(mc -> mc.levelRenderer.hasRenderedAllSections()) ? pronto[0] + 1 : 0) >= 12);
			palco.esperar(20);
			palco.foto(slug + "_" + (i + 1));
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.comando("kill @e[type=!player,distance=..60,tag=pagina]");
	}

	private static MestreEntity dono(net.minecraft.server.level.ServerPlayer p, String slug) {
		return p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(80), m -> m.slug().equals(slug) && m.casa() != null).stream().findFirst().orElse(null);
	}

	/** Uma fila em arco, olhando para quem fotografa. */
	private void fila(List<String> quem, double espaco, double fundo, Vec3 centro, Vec3 rumo, Vec3 lado) {
		for (int i = 0; i < quem.size(); i++) {
			final double x = (i - (quem.size() - 1) / 2.0) * espaco;
			um(quem.get(i), centro.add(lado.scale(x)).add(rumo.scale(fundo - x * x * 0.035)), rumo, x * 2.4);
		}
	}

	/** Um galeto parado, virado para quem fotografa e mais {@code torto} graus. */
	private void um(String id, Vec3 onde, Vec3 rumo, double torto) {
		final double yaw = Math.toDegrees(Math.atan2(rumo.x, -rumo.z)) + torto;
		final int chao = palco.noServidor(p -> p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(onde.x), (int) Math.floor(onde.z)));
		palco.comando(String.format(Locale.ROOT, "summon galetocraft:%s %.2f %d %.2f {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[%.1ff,0f],Tags:[\"pagina\"]}", id, onde.x, chao, onde.z, yaw));
	}
}
