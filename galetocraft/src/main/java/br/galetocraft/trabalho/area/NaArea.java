package br.galetocraft.trabalho.area;

import java.util.EnumMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.companheiro.ComServico;
import br.galetocraft.trabalho.companheiro.Companheiro;
import br.galetocraft.trabalho.companheiro.Ordem;
import br.galetocraft.trabalho.companheiro.Ordens;
import br.galetocraft.trabalho.companheiro.Tarefa;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A tecla numa estaca marcada: quem anda com a pessoa vai trabalhar naquela área. Uma para cada {@link Faina}. */
public final class NaArea implements Ordem {
	/** Ele trabalha até esta distância da pessoa: a área é grande. */
	private static final double LONGE = 64;
	private static final Map<Faina, NaArea> TODAS = new EnumMap<>(Faina.class);

	private final Faina faina;

	private NaArea(Faina faina) {
		this.faina = faina;
	}

	public static void registrar() {
		for (Faina f : Faina.values()) {
			TODAS.put(f, new NaArea(f));
			Ordens.registrar(6, TODAS.get(f));
		}
	}

	/** A pessoa acaba de marcar: quem está à toa do lado dela e sabe já começa. Sem base por perto, o do Bando sai para isso. */
	static boolean chamar(ServerPlayer quem, Estaca e, boolean naBase) {
		return Companheiro.mandar(quem, TODAS.get(e.area().faina()), e.getBlockPos(), !naBase);
	}

	@Override
	public Talento talento() {
		return faina.talento();
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return quem.level().getBlockEntity(alvo) instanceof Estaca e && e.area() != null && e.area().faina() == faina && !e.pronta() && e.ligado() && e.ehDe(quem);
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		return serve(quem, alvo, face, naMao) ? new Trabalhar((Estaca) quem.level().getBlockEntity(alvo), Talentos.nivel(galeto, faina.talento())) : null;
	}

	private static final class Trabalhar extends ComServico {
		private final Estaca estaca;
		private final Area area;

		Trabalhar(Estaca estaca, int nivel) {
			super(new Servente(estaca), nivel);
			this.estaca = estaca;
			this.area = estaca.area();
		}

		/** Mudaram a área: ele larga esta. Acabou: ainda leva o que tem no papo. */
		@Override
		protected boolean vale() {
			return !estaca.isRemoved() && estaca.ligado() && area.equals(estaca.area());
		}

		@Override
		public double longe() {
			return LONGE;
		}

		@Override
		public int total() {
			return area.faina().acaba() ? feitos() + Math.max(0, estaca.total() - estaca.feitas()) : 0;
		}

		@Override
		public void encerrar(ServerPlayer quem) {
			super.encerrar(quem);
			if (area.faina() == Faina.CONSTRUIR && vale() && !estaca.pronta() && estaca.material(quem.level()) == null)
				quem.displayClientMessage(br.galetocraft.texto.Textos.t("area.sem_material"), true);
		}
	}
}
