package br.galetocraft.trabalho;

import java.util.Locale;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.texto.Textos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * O jeito de cada galeto trabalhar: a mania que ele tem e o que ela traz de bom. Dois irmãos da mesma espécie não são iguais. Não se guarda em
 * lugar nenhum: sai de quem ele é, e por isso é o mesmo para sempre, no Bando, na Caixa e na base. Os números estão em {@code base.json}.
 */
public enum Jeito {
	/** Admira o que fez: a Pancada de Mestre dele faz um bloco a mais. */
	CAPRICHOSO("jeito_admira"),
	/** Enxuga a testa e já vai para o próximo: é mais rápido. */
	LIGEIRO("jeito_enxuga"),
	/** Trabalha cantando: a toada dele enche em dobro. */
	CANTADOR("cantar"),
	/** Bate na barriga: o cocho vale em dobro para ele. */
	COMILAO("jeito_barriga"),
	/** Espia tudo: de vez em quando acha uma coisinha. */
	CURIOSO("jeito_espia"),
	/** Espreguiça: volta da soneca com a toada cheia. */
	DORMINHOCO("jeito_estica"),
	/** Aplaude os outros: a toada de quem trabalha perto dele enche mais. */
	AMIGAO("aplaudir"),
	/** Ajeita o chapéu e vira a noite. */
	CORUJAO("jeito_chapeu");

	/** O clipe da mania dele. */
	public final String mania;

	Jeito(String mania) {
		this.mania = mania;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Jeito de(UUID galeto) {
		return values()[Math.floorMod(Mth.murmurHash3Mixer(galeto.hashCode()), values().length)];
	}

	public static Jeito de(Guardado g) {
		return de(g.id());
	}

	/** "Caprichoso". */
	public Component nome() {
		return Textos.t("jeito." + id());
	}

	/** O que ele traz de bom, numa linha. */
	public Component frase() {
		return Textos.t("jeito." + id() + ".frase", switch (this) {
			case LIGEIRO -> Toada.ligeiro();
			case CURIOSO -> Toada.acha();
			default -> Toada.emenda();
		});
	}

	/** O desenho de 16 x 16 (sprite de interface). */
	public Identifier desenho() {
		return GaletocraftMod.id("trabalho/jeito/" + id());
	}
}
