package br.galetocraft.registro;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.Vozes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Sons do mod. Quase todos apontam para um som do próprio Minecraft em sounds.json; os do concurso de canto e as vozes de cada espécie são
 * do mod, feitos por conta em ferramentas/sons. Existem com nome próprio para o jogador poder baixar ou calar cada grupo (client/Opcoes): "voz.*",
 * "canto_raro.*" e "banda.*".
 */
public final class ModSons {
	/** Cacarejo de um galeto: tocar no tom da espécie ({@link br.galetocraft.entidade.Vozes#tom}). */
	public static final SoundEvent VOZ = registrar("voz.canto");
	/** Apanhou. */
	public static final SoundEvent VOZ_DOR = registrar("voz.dor");
	/** Caiu. */
	public static final SoundEvent VOZ_QUEDA = registrar("voz.queda");

	/** A nota comprida do concurso de canto e a que quebra no meio, da mais grossa à mais fina: {@link br.galetocraft.entidade.Vozes#nota}. */
	public static final SoundEvent[] NOTAS = { registrar("voz.nota.grave"), registrar("voz.nota"), registrar("voz.nota.aguda"), registrar("voz.nota.fina") },
			DESAFINADAS = { registrar("voz.desafina.grave"), registrar("voz.desafina"), registrar("voz.desafina.aguda"), registrar("voz.desafina.fina") };
	/** O largo inteiro bate palmas. */
	public static final SoundEvent PALMAS = registrar("palmas");

	/** O berrante do Mestre que acabou de chegar (chifre de cabra). */
	public static final SoundEvent BERRANTE = registrar("berrante");

	/** A bandinha da Torcida (quem toca: client/banda/Bandinha). O triângulo abafado é a batida seca, com a mão nele. */
	public static final SoundEvent ZABUMBA = registrar("banda.zabumba"), CAIXA = registrar("banda.caixa"), TRIANGULO = registrar("banda.triangulo"),
			TRIANGULO_ABAFADO = registrar("banda.triangulo.abafado"), PIFANO = registrar("banda.pifano");

	/** A captura (client/captura/FeixeDaPena): o feixe prende, a pedra bate e soa, e o que toca quando ele vem ou escapa. */
	public static final SoundEvent PENA_PRENDE = registrar("pena.prende"), PENA_BATE = registrar("pena.bate"), PENA_PULSA = registrar("pena.pulsa"),
			PENA_ESTOURA = registrar("pena.estoura"), PENA_ALEGRIA = registrar("pena.alegria"), PENA_BRINDE = registrar("pena.brinde"), PENA_ESCAPOU = registrar("pena.escapou");

	private ModSons() {}

	/** Registra um som; o nome tem de estar em assets/galetocraft/sounds.json. */
	public static SoundEvent registrar(String nome) {
		final Identifier id = GaletocraftMod.id(nome);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** Um som que já está registrado, pelo nome (as vozes: {@link Vozes#nome}). */
	public static SoundEvent voz(String nome) {
		return BuiltInRegistries.SOUND_EVENT.getValue(GaletocraftMod.id(nome));
	}

	public static void registrar() {
		for (Especie e : DadosGaletocraft.get().especies())
			if (Vozes.nova(e.id())) // as outras ainda não têm voz própria: usam o cacarejo
				for (Vozes.Som som : Vozes.Som.values())
					registrar("voz." + e.id() + "." + som.id());
	}
}
