package br.galetocraft.rinha;

import java.util.Locale;

import br.galetocraft.dados.Regras;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Os planos infalíveis do Trio do Papo Furado. Cada um muda uma regra da Rinha, quase sempre contra eles mesmos. */
public enum Plano {
	/** O primeiro galeto deles passa a primeira rodada fingindo que é moita. */
	MOITA,
	/** A rede caiu em cima deles: os três entram com metade do fôlego. */
	REDE,
	/** O combinado era chamar um e mandar outro sem parar: no fim de cada rodada, eles trocam de galeto. */
	RODIZIO,
	/** Chão ensaboado: quem tem menos Agilidade age primeiro. */
	SABAO,
	/** Três regadores em cima de uma árvore: chove até o fim. */
	REGADOR,
	/** A claque foi paga e torce para o lado errado: a Torcida do jogador começa cheia. */
	CLAQUE,
	/** A cantiga era para o galeto dos outros: de três em três rodadas, quem dorme é o deles. */
	CANTIGA,
	/** Os três deles vêm fantasiados dos três do jogador. */
	FANTASIA;

	/** De quantas em quantas rodadas a cantiga pega. */
	private static final int COCHILA = 3;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** O que o galeto {@code i} deles leva na cabeça antes da luta: por ali já dá para desconfiar do plano. */
	public ItemStack naCabeca(int i) {
		return new ItemStack(switch (this) {
			case MOITA -> i == 0 ? Items.FLOWERING_AZALEA : Items.AIR;
			case REDE -> Items.COBWEB;
			case RODIZIO -> ModItens.APITO_DE_TAQUARA;
			case SABAO -> Items.WHITE_WOOL;
			case REGADOR -> Items.WATER_BUCKET;
			case CLAQUE -> ItemDeRinha.MATRACA.item();
			case CANTIGA -> Items.NOTE_BLOCK;
			case FANTASIA -> Items.CARVED_PUMPKIN;
		});
	}

	public static Plano de(String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
	}

	public String nome(Textos.Lingua l) {
		return Textos.em(l, "trio.plano." + id());
	}

	/** A regra que ele muda, para a tela de antes da luta. */
	public String regra(Textos.Lingua l) {
		return Textos.em(l, "trio.plano." + id() + ".regra");
	}

	/** Dois deles já são regras que o jogo conhece. */
	public @Nullable Mote mote() {
		return this == SABAO ? Mote.DEVAGAR : this == REGADOR ? Mote.CHUVA : null;
	}

	/** Põe o plano nesta luta. */
	public Desafio armar(Desafio d) {
		return d.comMote(mote(), null).comChefe(chefe());
	}

	Chefe chefe() {
		return new Chefe(1) {
			@Override
			void aoArmar(Rinha r) {
				if (Plano.this == REDE)
					r.advs.forEach(c -> c.folegoAoEntrar = Regras.ENERGIA_MAX / 2);
			}

			@Override
			void aoComecar(Rinha r) {
				if (Plano.this == CLAQUE)
					r.animarEmprestado(Torcida.PONTA, r.t("trio.claque"));
				if (Plano.this == MOITA && r.entAdv != null)
					r.entAdv.levar(naCabeca(0));
			}

			@Override
			void aoVirarRodada(Rinha r) {
				if (Plano.this == RODIZIO)
					r.rodizio(r.t("trio.rodizio.sai", r.nomeDele()), entra -> r.t("trio.rodizio.entra", entra.nome()));
				if (Plano.this == MOITA && r.entAdv != null)
					r.entAdv.levar(ItemStack.EMPTY);
			}

			@Override
			boolean quieto(Rinha r) {
				return Plano.this == MOITA ? r.turno() == 1 : Plano.this == CANTIGA && r.turno() % COCHILA == 0;
			}

			@Override
			String porQueNaoAge(Rinha r) {
				return r.t("trio." + id() + ".parado", r.nomeDele());
			}

			@Override
			@Nullable Aviso aviso(Rinha r) {
				return switch (Plano.this) {
					case MOITA -> r.turno() == 1 ? new Aviso(r.t("trio.moita.aviso"), false) : null;
					case CANTIGA -> new Aviso(r.t(quieto(r) ? "trio.cantiga.aviso" : "trio.cantiga.aviso.falta"), false);
					case RODIZIO -> r.advs.stream().filter(Combatente::vivo).count() > 1 ? new Aviso(r.t("trio.rodizio.aviso"), false) : null;
					case REDE -> new Aviso(r.t("trio.rede.aviso"), false);
					default -> null;
				};
			}
		};
	}
}
