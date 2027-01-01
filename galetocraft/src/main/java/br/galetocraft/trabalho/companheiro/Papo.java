package br.galetocraft.trabalho.companheiro;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Cata;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O que ele derruba cai no chão, de verdade, no lugar do bloco. Depois de um instante ele cata o que está ao pé dele e, perto da pessoa,
 * joga para ela, uma pilha de cada vez. O que não cabe na mochila dela vai para o alforje; nada se perde se ele é recolhido.
 */
final class Papo {
	/** De quanto em quanto tempo ele joga uma pilha (ticks), e a que distância da pessoa. */
	private static final int JOGA = 5;
	private static final double PERTO = 7;
	/** Com tantas pilhas ele para e vai entregar. */
	private static final int CHEIO = 16;

	/** O que ele jogou e em que tick tem de estar com a pessoa, tenha batido no que for pelo caminho. */
	private record Voo(ItemEntity oque, int chega) {}

	private final Cata cata = new Cata();
	private final List<Voo> voando = new ArrayList<>();
	private int jogaEm;
	private boolean entregando;

	/** Isto saiu daqui: cai no chão. */
	void cair(ServerPlayer quem, ServerLevel mundo, Vec3 onde, List<ItemStack> oque) {
		if (mundo != quem.level()) {
			oque.forEach(cata::devolver);
			return;
		}
		final GaloEntity c = Companheiro.corpo(quem);
		cata.cair(mundo, onde, c == null ? null : c.position(), oque);
	}

	/** O mesmo, num pulo até o pé dele: o peixe que sai da água. */
	void pular(ServerPlayer quem, Vec3 deOnde, @Nullable GaloEntity c, List<ItemStack> oque) {
		cata.pular(quem.level(), deOnde, c == null ? quem.position() : c.position(), oque);
	}

	/** Este já estava no chão, e é para ele catar. */
	void catar(ItemEntity i) {
		cata.catar(i);
	}

	/** Mais um tick: cata o que está ao pé dele e joga para a pessoa o que ele leva. Devolve quantas pilhas pegou. */
	int viver(ServerPlayer quem, @Nullable GaloEntity c, int agora) {
		final int pegou = cata.recolher(quem.level(), c);
		voando.removeIf(v -> chegou(quem, v, agora));
		if (cata.pilhas() == 0)
			entregando = false;
		else if (cata.pilhas() >= CHEIO)
			entregando = true;
		if (cata.pilhas() > 0 && agora >= jogaEm && c != null && c.position().closerThan(quem.position(), PERTO + c.getBbWidth() / 2)) {
			jogaEm = agora + JOGA;
			jogar(quem, c, cata.tirar(), agora);
		}
		return pegou;
	}

	/** Do bico para a pessoa, num arco. Não cabe na mochila: fica no alforje; nem lá: cai ao pé dela. */
	private void jogar(ServerPlayer quem, GaloEntity c, ItemStack s, int agora) {
		if (!cabe(quem, s))
			Alforje.guardar(quem, s);
		if (s.isEmpty())
			return;
		final ServerLevel mundo = quem.level();
		final Vec3 bico = c.position().add(Vec3.directionFromRotation(0, c.yBodyRot).scale(c.getBbWidth() * 0.4)).add(0, c.getBbHeight() * 0.75, 0);
		final Vec3 ate = quem.position().add(0, 0.6, 0).subtract(bico);
		final double plano = Math.hypot(ate.x, ate.z), tempo = 6 + plano * 1.4; // em ticks: de perto, um pulinho; de longe, um arco
		final ItemEntity i = new ItemEntity(mundo, bico.x, bico.y, bico.z, s, ate.x / tempo, ate.y / tempo + 0.02 * tempo, ate.z / tempo);
		i.setPickUpDelay(4);
		i.setTarget(quem.getUUID());
		i.setThrower(quem); // é dela: nenhum galeto volta a catar
		mundo.addFreshEntity(i);
		voando.add(new Voo(i, agora + (int) tempo + 2));
		mundo.playSound(null, bico.x, bico.y, bico.z, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.NEUTRAL, 0.35f, 1.3f + mundo.getRandom().nextFloat() * 0.3f);
	}

	/** Já está com ela? O que bateu numa parede vai até ela do mesmo jeito. */
	private static boolean chegou(ServerPlayer quem, Voo v, int agora) {
		if (v.oque.isAlive() && agora >= v.chega)
			v.oque.playerTouch(quem);
		return !v.oque.isAlive() || agora >= v.chega;
	}

	/** Na mochila e no alforje; o que não coube fica na pilha. */
	private static void guardar(ServerPlayer quem, ItemStack s) {
		quem.getInventory().add(s);
		Alforje.guardar(quem, s);
	}

	private static boolean cabe(ServerPlayer quem, ItemStack s) {
		return quem.getInventory().getFreeSlot() >= 0 || quem.getInventory().getSlotWithRemainingSpace(s) >= 0;
	}

	/** Está carregado demais, ou acabou o serviço longe da pessoa: vai até ela antes de continuar. */
	boolean entregando() {
		return entregando;
	}

	boolean leva() {
		return cata.pilhas() > 0 || !voando.isEmpty();
	}

	/** O mais perto dos que ainda estão no chão, para ele ir buscar (null = nenhum). */
	@Nullable ItemEntity maisPerto(Vec3 daqui) {
		return cata.maisPerto(daqui);
	}

	/** Até este o corpo dele não vai: ele puxa com o bico. */
	void puxar(GaloEntity c, ItemEntity i) {
		cata.puxar(c, i);
	}

	int noChao() {
		return cata.noChao();
	}

	/** Há o que catar a esta distância da pessoa? O que acabou de cair ainda vai parar. */
	boolean haPerto(Vec3 pessoa, double longe) {
		final ItemEntity i = cata.noChao() == 0 ? null : cata.maisPerto(pessoa);
		return cata.noChao() > 0 && (i == null || i.position().closerThan(pessoa, longe));
	}

	/** Ele vai embora agora: o que levava e o que ainda ia catar vão direto para a pessoa. Ela morreu: cai tudo ali, com o que era dela. */
	void esvaziar(ServerPlayer quem) {
		if (!quem.isAlive() && !quem.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
			for (ItemStack s : cata.soltar())
				Containers.dropItemStack(quem.level(), quem.getX(), quem.getY(), quem.getZ(), s);
			return;
		}
		voando.removeIf(v -> chegou(quem, v, v.chega));
		for (ItemStack s : cata.esvaziar(quem.level())) {
			guardar(quem, s);
			if (!s.isEmpty())
				quem.drop(s, false);
		}
	}
}
