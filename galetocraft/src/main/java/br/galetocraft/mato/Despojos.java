package br.galetocraft.mato;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mato.Leitura.Monte;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.EventosRinha;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O que um galeto do mato deixa cair para quem joga ({@code galetocraft_dados/despojos.json}): carne, penas, o material dele e, às
 * vezes, o raro. É por aqui que o mundo sem bichos volta a ter carne, couro, linha, pólvora, vara de blaze e pérola do Ender, e
 * cada coisa tem um endereço: quem precisa de pólvora vai atrás de quem a deixa.
 * <p>
 * Só quem vence no mato recebe. Contra gente, na cadeira ou na escada não cai nada: ali ninguém pode lutar de novo em cima do
 * mesmo adversário para juntar material. A XP de gente vem de toda Rinha que também dá XP ao galeto.
 */
public final class Despojos {
	/** O que uma espécie deixa sempre e o raro dela. */
	public record DaEspecie(ItemStack deixa, ItemStack raro) {}

	/** O que caiu de um, e se o raro dele veio junto. */
	record Queda(List<ItemStack> coisas, boolean raro) {}

	private record Dela(Monte deixa, Monte raro) {}

	private record DoMundo(List<Monte> deixa, List<Monte> raro) {}

	private record PorQuilo(double ate, int quantas) {}

	private static final JsonObject O = Leitura.ler("despojos.json");
	private static final int PENAS_DE = O.getAsJsonArray("penas").get(0).getAsInt(), PENAS_ATE = O.getAsJsonArray("penas").get(1).getAsInt();
	private static final int MAIS_UM = O.get("mais_um_a_cada").getAsInt(), BRAVO = O.get("bravo").getAsInt();
	private static final int XP_BASE = xp("base"), XP_NIVEIS = xp("um_a_cada");
	static final int XP_NA_MAO = xp("bravo_na_mao");
	private static final List<PorQuilo> CARNE = O.getAsJsonArray("carne_por_kg").asList().stream()
			.map(e -> new PorQuilo(e.getAsJsonArray().get(0).getAsDouble(), e.getAsJsonArray().get(1).getAsInt())).toList();
	/** O dia ({@link Dia}) em que este galeto perdeu uma pena de susto. */
	private static final AttachmentType<Long> PERDEU = AttachmentRegistry.create(GaletocraftMod.id("perdeu_pena"), b -> b.persistent(Codec.LONG));
	private static final Map<String, Integer> RARO = new HashMap<>();
	private static final Map<String, Dela> ESPECIES = new HashMap<>();
	private static final Map<Identifier, DoMundo> MUNDOS = new HashMap<>();

	static {
		O.getAsJsonObject("raro_em_cem").entrySet().forEach(e -> RARO.put(e.getKey(), e.getValue().getAsInt()));
		for (Map.Entry<String, JsonElement> e : O.getAsJsonObject("especies").entrySet())
			ESPECIES.put(e.getKey(), new Dela(Leitura.monte(texto(e, "deixa")), Leitura.monte(texto(e, "raro"))));
		for (Map.Entry<String, JsonElement> e : O.getAsJsonObject("mundos").entrySet())
			MUNDOS.put(Identifier.parse(e.getKey()), new DoMundo(montes(e, "deixa"), montes(e, "raro")));
	}

	private Despojos() {}

	private static int xp(String campo) {
		return O.getAsJsonObject("xp").get(campo).getAsInt();
	}

	private static String texto(Map.Entry<String, JsonElement> e, String campo) {
		return e.getValue().getAsJsonObject().get(campo).getAsString();
	}

	private static List<Monte> montes(Map.Entry<String, JsonElement> e, String campo) {
		return e.getValue().getAsJsonObject().getAsJsonArray(campo).asList().stream().map(m -> Leitura.monte(m.getAsString())).toList();
	}

	static void registrar() {
		for (Especie e : DadosGaletocraft.get().especies())
			if (!ESPECIES.containsKey(e.id()))
				throw new IllegalStateException("despojos.json não diz o que " + e.id() + " deixa");
		EventosRinha.TERMINOU.register(Despojos::terminou);
	}

	private static void terminou(EventosRinha.Resultado r) {
		final ServerPlayer p = r.jogador();
		if (!p.isAlive())
			return;
		final ServerLevel mundo = (ServerLevel) p.level();
		if (!r.premiadas().isEmpty())
			ExperienceOrb.award(mundo, p.position().add(0, 0.5, 0), r.premiadas().stream().mapToInt(Despojos::xpDaRinha).sum());
		final GaloEntity g = r.indomado();
		if (r.venceu() && r.noMato() && g != null && g.dadosEspecie() != null && g.level() == mundo) {
			for (int i = 0; i < Math.max(1, r.adversarios().size()); i++) { // cada um da turma deixa o seu
				final Queda q = daRinha(g.dadosEspecie(), r.nivelAdv(), g.bravo(), mundo.dimension().identifier(), p.getRandom());
				soltar(mundo, naFrente(mundo, p, g.position()), p, 0.03, q.coisas());
				Trilha.despojo(p, g.especie(), q.raro());
			}
		}
	}

	/** Quanta XP de gente rende vencer alguém deste nível: 5 no nível 1, 15 no nível 50. */
	public static int xpDaRinha(int nivel) {
		return XP_BASE + nivel / XP_NIVEIS;
	}

	/** De cada cem, quantas vezes vem o raro desta raridade ("Comum", "Lendário Original"...). */
	public static int chanceDoRaro(String raridade, boolean bravo) {
		final String nome = Nomes.raridade(raridade);
		final int c = RARO.entrySet().stream().filter(e -> nome.startsWith(e.getKey())).mapToInt(Map.Entry::getValue).findFirst().orElse(0);
		return Math.min(100, bravo ? c * BRAVO : c);
	}

	/** O que esta espécie deixa, para mostrar no Galetário (null se ela não está na tabela). */
	public static @Nullable DaEspecie de(String especie) {
		final Dela d = ESPECIES.get(especie);
		return d == null ? null : new DaEspecie(new ItemStack(d.deixa().item(), d.deixa().ate()), new ItemStack(d.raro().item(), d.raro().ate()));
	}

	/** Carne e penas: o que todo galeto deixa. O de Fogo já deixa a carne no ponto. */
	static List<ItemStack> carneEPenas(Especie e, RandomSource sorte) {
		final int carnes = CARNE.stream().filter(c -> e.pesoKg() <= c.ate()).findFirst().orElse(CARNE.getLast()).quantas();
		final List<ItemStack> l = new ArrayList<>();
		l.add(new ItemStack(e.elementos().contains(Elemento.FOGO) ? Items.COOKED_CHICKEN : Items.CHICKEN, carnes));
		l.add(new ItemStack(Items.FEATHER, PENAS_DE + sorte.nextInt(PENAS_ATE - PENAS_DE + 1)));
		return l;
	}

	/** Levou um susto de alguém: uma pena fica pelo caminho, uma vez por dia. */
	public static void perdeUmaPena(GaloEntity g, Player quem) {
		final ServerLevel mundo = (ServerLevel) g.level();
		if (!(quem instanceof ServerPlayer p) || g.papel() != Papel.MATO || g.getAttachedOrElse(PERDEU, -1L) == Dia.hoje(mundo))
			return;
		g.setAttached(PERDEU, Dia.hoje(mundo));
		largar(mundo, g, p, List.of(new ItemStack(Items.FEATHER)));
	}

	/** Perdeu uma briga para outro galeto: uma ou duas penas no chão e, uma vez em cada três, o que a espécie dele deixa. É de quem achar. */
	static void daBriga(ServerLevel mundo, GaloEntity g) {
		final RandomSource sorte = mundo.getRandom();
		final List<ItemStack> l = new ArrayList<>();
		l.add(new ItemStack(Items.FEATHER, 1 + sorte.nextInt(2)));
		final Dela d = ESPECIES.get(g.especie());
		if (d != null && sorte.nextInt(3) == 0)
			l.add(d.deixa().pilha(sorte, 0));
		for (ItemStack pilha : l) {
			final ItemEntity e = new ItemEntity(mundo, g.getX(), g.getY(0.5), g.getZ(), pilha, (sorte.nextDouble() - 0.5) * 0.2, 0.22, (sorte.nextDouble() - 0.5) * 0.2);
			e.setDefaultPickUpDelay();
			mundo.addFreshEntity(e);
		}
	}

	/** Tudo o que cai de quem perdeu a Rinha neste mundo. */
	static Queda daRinha(Especie e, int nivel, boolean bravo, Identifier mundo, RandomSource sorte) {
		final List<ItemStack> l = carneEPenas(e, sorte);
		final Dela d = ESPECIES.get(e.id());
		final int chance = chanceDoRaro(e.raridade(), bravo);
		l.add(d.deixa().pilha(sorte, nivel / MAIS_UM));
		final boolean raro = sorte.nextInt(100) < chance;
		if (raro)
			l.add(d.raro().pilha(sorte, 0));
		final DoMundo dali = MUNDOS.get(mundo);
		if (dali != null) {
			l.add(dali.deixa().get(sorte.nextInt(dali.deixa().size())).pilha(sorte, 0));
			if (sorte.nextInt(100) < chance)
				l.add(dali.raro().get(sorte.nextInt(dali.raro().size())).pilha(sorte, 0));
		}
		return new Queda(l, raro);
	}

	/**
	 * A dois passos de quem ganhou, para o lado do vencido: a Rinha pode acabar longe, no escuro ou por cima da lava, e o que ele deixou tem de
	 * ficar à vista. Se ali é parede ou não tem chão, aos pés de quem ganhou.
	 */
	private static Vec3 naFrente(ServerLevel mundo, ServerPlayer p, Vec3 vencido) {
		final Vec3 rumo = vencido.subtract(p.position()).multiply(1, 0, 1), pe = p.position().add(0, 0.5, 0);
		if (rumo.lengthSqr() < 0.01)
			return pe;
		final Vec3 la = pe.add(rumo.normalize().scale(Math.min(2.2, rumo.length())));
		final BlockPos b = BlockPos.containing(la);
		final boolean livre = mundo.getBlockState(b).getCollisionShape(mundo, b).isEmpty() && mundo.getFluidState(b).isEmpty();
		return livre && BlockPos.betweenClosedStream(b.below(2), b.below()).anyMatch(c -> !mundo.getBlockState(c).getCollisionShape(mundo, c).isEmpty())
				&& BlockPos.betweenClosedStream(b.below(2), b).allMatch(c -> mundo.getFluidState(c).isEmpty()) ? la : pe;
	}

	/** Caem de um galeto, num pulinho para o lado de quem mexeu com ele. */
	static void largar(ServerLevel mundo, GaloEntity de, ServerPlayer para, List<ItemStack> coisas) {
		soltar(mundo, new Vec3(de.getX(), de.getY(0.5), de.getZ()), para, 0.16, coisas);
	}

	private static void soltar(ServerLevel mundo, Vec3 onde, ServerPlayer para, double forca, List<ItemStack> coisas) {
		final Vec3 rumo = para.position().subtract(onde).multiply(1, 0, 1), pulo = rumo.lengthSqr() < 0.01 ? Vec3.ZERO : rumo.normalize().scale(forca);
		for (ItemStack pilha : coisas) {
			final ItemEntity e = new ItemEntity(mundo, onde.x, onde.y, onde.z, pilha, pulo.x + (mundo.getRandom().nextDouble() - 0.5) * 0.12, 0.2,
					pulo.z + (mundo.getRandom().nextDouble() - 0.5) * 0.12);
			e.setDefaultPickUpDelay();
			mundo.addFreshEntity(e);
		}
		mundo.playSound(null, onde.x, onde.y, onde.z, SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 0.8f, 0.9f + mundo.getRandom().nextFloat() * 0.2f);
	}
}
