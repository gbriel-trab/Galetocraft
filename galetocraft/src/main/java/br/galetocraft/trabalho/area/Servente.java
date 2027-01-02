package br.galetocraft.trabalho.area;

import java.util.List;

import org.jspecify.annotations.Nullable;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Bicada;
import br.galetocraft.trabalho.Cata;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Servico;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Tombo;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.companheiro.Arvore;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Um galeto na área marcada: vai até um bloco, bica até ele soltar, cata o que caiu e leva para o baú da estaca. Quando levanta um muro,
 * busca antes os blocos.
 */
public final class Servente implements Servico {
	/** Com tantos itens, ou tantas pilhas, no papo ele vai entregar; com tantas pilhas pelo chão, para e cata. */
	private static final int ENTREGA = 48, PILHAS = 6, ESPALHADO = 8;
	/** Quantos blocos ele traz de cada vez para o muro. */
	private static final int TRAZ = 32;
	/** Quanto insiste num item antes de o deixar, de quanto em quanto tempo tira uma pilha do papo, e quando fecha a tampa (ticks). */
	private static final int INSISTE = 160, TIRA = 6, FECHA = 10;
	/** Depois da Pancada de Mestre, de quanto em quanto cai cada bloco da emenda (ticks) e até onde está o seguinte. */
	private static final int EMENDA = 4;
	private static final double VIZINHO = 2.3;
	/** Uma vez em tantas ele para um instante e faz a mania dele. */
	private static final int MANIA = 8;
	/** De quanto em quanto olha de novo se há lugar no baú, ou serviço (ticks). */
	private static final int DE_NOVO = 20;

	private enum Passo { PROCURA, FAZ, EMENDA, TOMBA, CATA, ENTREGA, BUSCA, MANIA }

	private final Estaca estaca;
	private final Cata cata = new Cata();
	private final Bicada bicada = new Bicada();
	private Passo passo = Passo.PROCURA;
	private BlockPos onde;
	private @Nullable Arvore arvore;
	private @Nullable Tombo tombo;
	private @Nullable ItemEntity item;
	/** Os blocos da pessoa que ele trouxe para pôr. */
	private ItemStack mao = ItemStack.EMPTY;
	private int relogio, feitos, bicadas, nivel = 1;
	/** Bica agora uma folha que está entre ele e o tronco. */
	private boolean ramo;
	private @Nullable GaloEntity corpo;
	/** O corpo dele não chega até este item. */
	private boolean longeDemais;

	public Servente(Estaca estaca) {
		this.estaca = estaca;
		this.onde = estaca.getBlockPos();
	}

	@Override
	public boolean andar(ServerLevel mundo, ServerPlayer quem, GaloEntity c, int nivel, double ritmo, boolean chegou) {
		this.nivel = nivel;
		corpo = c;
		cata.recolher(mundo, c);
		mostrar(c);
		estaca.trabalha(this, nivel);
		relogio++;
		return switch (passo) {
			case PROCURA -> procurar(mundo, c);
			case FAZ -> fazer(mundo, quem, c, ritmo, chegou);
			case EMENDA -> emendar(mundo, quem, c);
			case MANIA -> relogio < c.duracao(c.labuta().jeito().mania) || voltar();
			case TOMBA -> tombar(mundo, quem);
			case CATA -> catar(c);
			case ENTREGA -> entregar(mundo, c, chegou);
			case BUSCA -> buscar(mundo, c, chegou);
		};
	}

	private void ir(Passo p, BlockPos para) {
		passo = p;
		onde = para;
		relogio = 0;
	}

	/** O que ele leva, em cima da cabeça. */
	private void mostrar(GaloEntity c) {
		final ItemStack s = mao.isEmpty() ? cata.topo() : mao;
		c.levar(s, GaloEntity.pilha(mao.isEmpty() ? cata.quantos() : mao.getCount()));
	}

	// ---------------------------------------------------------------- escolher

	private boolean procurar(ServerLevel mundo, GaloEntity c) {
		final Roteiro r = estaca.roteiro(mundo);
		if (cata.quantos() >= ENTREGA || cata.pilhas() >= PILHAS || r == null && cata.pilhas() > 0) {
			paraEntregar(mundo);
			return true;
		}
		if (cata.noChao() >= ESPALHADO) {
			ir(Passo.CATA, onde);
			return true;
		}
		final BlockPos p = r == null ? null : estaca.reservar(this, mundo, c.position(), nivel);
		if (p == null) {
			if (cata.noChao() > 0)
				ir(Passo.CATA, onde);
			else if (cata.pilhas() > 0 || !mao.isEmpty())
				paraEntregar(mundo);
			else
				return false;
			return true;
		}
		if (r instanceof Muro && mao.isEmpty()) {
			final BlockPos fonte = estaca.material(mundo);
			estaca.soltar(this);
			if (fonte == null)
				return false;
			ir(Passo.BUSCA, fonte);
			return true;
		}
		arvore = r.arvore(mundo, p);
		ramo = false;
		ir(Passo.FAZ, arvore == null ? p : Tombo.pe(arvore, c.position()));
		return true;
	}

	private void paraEntregar(ServerLevel mundo) {
		final ItemStack leva = cata.pilhas() > 0 ? cata.topo() : mao;
		ir(Passo.ENTREGA, estaca.deposito(mundo, leva));
	}

	// ---------------------------------------------------------------- fazer

	private boolean fazer(ServerLevel mundo, ServerPlayer quem, GaloEntity c, double ritmo, boolean chegou) {
		final Roteiro r = estaca.roteiro(mundo);
		final BlockPos p = estaca.reserva(this);
		if (r == null || p == null || relogio % DE_NOVO == 0 && !r.serve(mundo, p, nivel)) {
			soltar(mundo, c, r, p, false);
			return true;
		}
		if (!chegou)
			return true;
		final Talento gesto = estaca.talento();
		if (arvore != null && ramo) {
			if (bicada.bicar(mundo, c, onde, Bicada.quantas(mundo.getBlockState(onde).getDestroySpeed(mundo, onde), ritmo), Talento.LENHA)) {
				final List<ItemStack> folha = Maos.quebrar(mundo, quem, onde, ItemStack.EMPTY, c);
				if (folha == null)
					estaca.pular(p);
				else
					cata.cair(mundo, Vec3.atCenterOf(onde), c.position(), folha);
				ramo = false;
				onde = Tombo.pe(arvore, c.position());
			}
			return true;
		}
		if (arvore != null) {
			final boolean cai = bicada.bicar(mundo, c, onde, Tombo.bicadas(arvore, ritmo), Talento.LENHA);
			if (bicada.bateu())
				Tombo.tremer(mundo, arvore);
			if (cai) {
				tombo = Tombo.derrubar(mundo, quem, c, c.position(), arvore, ItemStack.EMPTY);
				passo = Passo.TOMBA;
			}
			return true;
		}
		if (bicadas == 0)
			bicadas = r.bicadas(mundo, p, ritmo);
		if (!bicada.bicar(mundo, c, p, bicadas, gesto))
			return true;
		final boolean fez = bloco(mundo, quem, c, r, p);
		soltar(mundo, c, r, p, fez);
		if (!fez)
			return true;
		if (bicada.emendar())
			ir(Passo.EMENDA, onde);
		else if (feitos > 0 && c.getRandom().nextInt(MANIA) == 0 && c.tocar(c.labuta().jeito().mania))
			ir(Passo.MANIA, onde);
		return true;
	}

	/** Faz este bloco agora: quebra, colhe, planta ou põe, e guarda o que ele der. */
	private boolean bloco(ServerLevel mundo, ServerPlayer quem, GaloEntity c, Roteiro r, BlockPos p) {
		final List<ItemStack> deu = r.serve(mundo, p, nivel) ? r.fazer(mundo, quem, c, p, nivel) : null;
		boolean fez = deu != null;
		if (fez) {
			cata.cair(mundo, Vec3.atCenterOf(p), c.position(), deu);
			if (r instanceof Muro) {
				fez = Muro.encaixar(mundo, quem, p, mao);
				if (fez) {
					mao.shrink(1);
					estaca.posto(p);
				}
			}
		}
		if (fez)
			fez();
		return fez;
	}

	/** A força da Pancada de Mestre corre para os blocos do lado: um de cada vez, sem ele sair do lugar. */
	private boolean emendar(ServerLevel mundo, ServerPlayer quem, GaloEntity c) {
		if (relogio % EMENDA != 0)
			return true;
		final Roteiro r = estaca.roteiro(mundo);
		final BlockPos p = r == null || r instanceof Muro && mao.isEmpty() ? null : estaca.reservar(this, mundo, Vec3.atCenterOf(onde), nivel);
		if (p == null || !p.closerToCenterThan(Vec3.atCenterOf(onde), VIZINHO) || r.arvore(mundo, p) != null) {
			estaca.soltar(this);
			return voltar();
		}
		final BlockState era = mundo.getBlockState(p);
		final boolean fez = bloco(mundo, quem, c, r, p);
		if (fez)
			Bicada.estalar(mundo, p, era);
		soltar(mundo, c, r, p, fez);
		if (fez && bicada.emendar())
			ir(Passo.EMENDA, onde); // sempre em volta do bloco em que ele bateu: nada se quebra longe dele
		return true;
	}

	private boolean voltar() {
		ir(Passo.PROCURA, onde);
		return true;
	}

	private void fez() {
		feitos++;
		estaca.maisUm();
	}

	/** Este bloco acabou, para bem ou para mal. */
	private void soltar(ServerLevel mundo, GaloEntity c, @Nullable Roteiro r, @Nullable BlockPos p, boolean fez) {
		bicada.parar(mundo, c);
		bicadas = 0;
		arvore = null;
		if (p != null && r != null) {
			r.riscar(p);
			if (!fez && r.serve(mundo, p, nivel))
				estaca.pular(p);
		}
		estaca.soltar(this);
		ir(Passo.PROCURA, onde);
	}

	private boolean tombar(ServerLevel mundo, ServerPlayer quem) {
		if (tombo.andar(quem, (o, l) -> cata.cair(mundo, o, null, l)))
			return true;
		tombo = null;
		arvore = null;
		fez();
		final Roteiro r = estaca.roteiro(mundo);
		final BlockPos p = estaca.reserva(this);
		if (r != null && p != null)
			r.riscar(p);
		estaca.soltar(this);
		ir(Passo.CATA, onde);
		return true;
	}

	// ---------------------------------------------------------------- o que caiu, e o baú

	private boolean catar(GaloEntity c) {
		if (cata.noChao() == 0 || cata.pilhas() >= 2 * PILHAS) {
			item = null;
			ir(Passo.PROCURA, onde);
			return true;
		}
		if (item != null && (longeDemais || relogio > INSISTE)) {
			cata.puxar(c, item);
			item = null;
		}
		longeDemais = false;
		if (item == null || !item.isAlive()) {
			item = cata.maisPerto(c.position());
			relogio = 0;
		}
		if (item != null)
			onde = item.blockPosition();
		return true;
	}

	/** Abre a tampa, põe uma pilha de cada vez e fecha. Não cabe? Fica ao lado, à espera. */
	private boolean entregar(ServerLevel mundo, GaloEntity c, boolean chegou) {
		if (!chegou) {
			relogio = 0;
			return true;
		}
		if (relogio == 1) {
			c.abrir(onde);
			c.trabalhar(Talento.CARGA);
		}
		if (cata.pilhas() == 0 && mao.isEmpty()) {
			if (relogio % TIRA != TIRA - 1)
				return true;
			c.abrir(null);
			ir(Passo.PROCURA, onde);
			return true;
		}
		if (relogio % TIRA != 0)
			return true;
		ItemStack s = cata.tirar();
		if (s == null) {
			s = mao;
			mao = ItemStack.EMPTY;
		}
		final ItemStack sobra = estaca.receber(mundo, onde, s);
		if (sobra.getCount() < s.getCount())
			mundo.playSound(null, onde, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.25f, 0.8f);
		if (!sobra.isEmpty()) { // outro baú, ou a espera
			cata.devolver(sobra);
			c.abrir(null);
			final BlockPos outro = estaca.deposito(mundo, sobra);
			ir(Passo.ENTREGA, outro);
			relogio = outro.equals(onde) ? 1 - DE_NOVO : 0;
			estaca.encheu();
		}
		return true;
	}

	private boolean buscar(ServerLevel mundo, GaloEntity c, boolean chegou) {
		if (!chegou) {
			relogio = 0;
			return true;
		}
		if (relogio == 1) {
			c.abrir(onde);
			c.trabalhar(Talento.CARGA);
		}
		if (relogio == FECHA - 2) {
			mao = estaca.tirarMaterial(mundo, onde, TRAZ);
			if (!mao.isEmpty())
				mundo.playSound(null, onde, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.25f, 1.2f);
		}
		if (relogio >= FECHA) {
			c.abrir(null);
			ir(Passo.PROCURA, onde);
		}
		return true;
	}

	// ---------------------------------------------------------------- o corpo

	@Override
	public BlockPos onde() {
		return onde;
	}

	@Override
	public Vec3 foco() {
		return tombo != null ? tombo.meio() : item != null && passo == Passo.CATA ? item.position().add(0, 0.2, 0) : Vec3.atCenterOf(onde);
	}

	/** Ele só anda atrás do que está fazendo: enquanto a árvore cai, olha. */
	@Override
	public double braco() {
		return passo == Passo.CATA ? 1.2 : Servico.super.braco();
	}

	@Override
	public void semLugar() {
		switch (passo) {
			case FAZ -> {
				if (arvore != null && !ramo && corpo != null) {
					final BlockPos folha = Tombo.ramo(corpo.level(), onde, corpo.position());
					if (folha != null) {
						ramo = true;
						onde = folha;
						return;
					}
				}
				ramo = false;
				final BlockPos p = estaca.reserva(this);
				if (p != null)
					estaca.naoAlcanca(p);
				estaca.soltar(this);
				arvore = null;
				bicadas = 0;
				ir(Passo.PROCURA, onde);
			}
			case CATA -> longeDemais = true;
			case ENTREGA, BUSCA -> onde = estaca.getBlockPos();
			default -> {}
		}
	}

	@Override
	public int feitos() {
		return feitos;
	}

	@Override
	public void largar(ServerLevel aqui, ServerPlayer quem, @Nullable GaloEntity c) {
		final ServerLevel mundo = (ServerLevel) estaca.getLevel(); // a pessoa pode já estar noutra dimensão
		if (tombo != null)
			tombo.acabar(quem, (o, l) -> cata.cair(mundo, o, null, l));
		tombo = null;
		bicada.parar(mundo, c);
		if (c != null) {
			c.abrir(null);
			c.levar(ItemStack.EMPTY);
		}
		for (ItemStack s : cata.esvaziar(mundo))
			estaca.entregarTudo(mundo, s);
		if (!mao.isEmpty())
			estaca.entregarTudo(mundo, mao);
		mao = ItemStack.EMPTY;
		estaca.saiu(this);
		passo = Passo.PROCURA;
	}
}
